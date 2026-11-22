package com.example.labwatch.ui.fragments;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.labwatch.R;
import com.example.labwatch.adapters.DashboardAdapter;
import com.example.labwatch.data.api.ApiClient;
import com.example.labwatch.data.models.Node;
import com.example.labwatch.data.models.NodesResponse;
import com.example.labwatch.data.models.Telemetry;
import com.google.android.material.snackbar.Snackbar;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// Дашборд «Показатели»: сводный статус всех узлов (онлайн + последние метрики)
public class DashboardFragment extends Fragment {

    private static final long REFRESH_INTERVAL_MS = 10000; // Период обновления дашборда

    private DashboardAdapter adapter;
    private TextView emptyText;

    private final Handler refreshHandler = new Handler(Looper.getMainLooper());

    // Runnable периодического обновления перезапускает сам себя
    private final Runnable refreshTask = new Runnable() {
        @Override
        public void run() {
            if (!isAdded()) return;
            loadDashboard();
            refreshHandler.postDelayed(this, REFRESH_INTERVAL_MS);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_dashboard, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView recycler = view.findViewById(R.id.dashboardRecycler);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new DashboardAdapter(this::openNodeDetails);
        recycler.setAdapter(adapter);

        emptyText = view.findViewById(R.id.dashboardEmpty);

        loadDashboard();
    }

    @Override
    public void onResume() {
        super.onResume();
        // Периодическое обновление только пока экран на переднем плане
        refreshHandler.removeCallbacks(refreshTask);
        refreshHandler.postDelayed(refreshTask, REFRESH_INTERVAL_MS);
    }

    @Override
    public void onPause() {
        refreshHandler.removeCallbacks(refreshTask);
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        refreshHandler.removeCallbacks(refreshTask);
        super.onDestroyView();
    }

    // Переход к экрану узла с его данными
    private void openNodeDetails(String nodeId) {
        requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.contentContainer, NodeDetailFragment.newInstance(nodeId))
                .addToBackStack(null)
                .commit();
    }

    // Список узлов + параллельный запрос latest по каждому
    private void loadDashboard() {
        ApiClient.getApi().fetchNodes().enqueue(new Callback<NodesResponse>() {
            @Override
            public void onResponse(@NonNull Call<NodesResponse> call, @NonNull Response<NodesResponse> response) {
                if (!isAdded() || getView() == null) return; // Экран мог смениться за время запроса

                if (response.isSuccessful() && response.body() != null) {
                    List<Node> nodes = response.body().getNodeIds().stream()
                            .map(Node::new)
                            .collect(java.util.stream.Collectors.toList());
                    adapter.setNodes(nodes);
                    emptyText.setVisibility(nodes.isEmpty() ? View.VISIBLE : View.GONE);

                    // Телеметрия по каждому узлу; 404 (нет данных ещё) — строка остаётся «Нет данных»
                    for (Node node : nodes) {
                        ApiClient.getApi().fetchLatest(node.getId()).enqueue(new Callback<Telemetry>() {
                            @Override
                            public void onResponse(@NonNull Call<Telemetry> call, @NonNull Response<Telemetry> response) {
                                if (!isAdded() || getView() == null) return;
                                if (response.isSuccessful() && response.body() != null) {
                                    adapter.updateTelemetry(node.getId(), response.body());
                                }
                            }

                            @Override
                            public void onFailure(@NonNull Call<Telemetry> call, @NonNull Throwable t) {
                                // Одиночный сбой не критичен — строка покажет «Нет данных»
                            }
                        });
                    }
                } else {
                    Toast.makeText(requireContext(), "Ошибка: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<NodesResponse> call, @NonNull Throwable t) {
                // Отказ приходит после таймаута сети, когда вью уже может быть разрушена
                if (!isAdded() || getView() == null) return;

                Snackbar.make(requireView(), "Нет связи с сервером", Snackbar.LENGTH_LONG)
                        .setAnchorView(requireActivity().findViewById(R.id.bottomNav))
                        .setAction("Повторить", v -> loadDashboard())
                        .show();
            }
        });
    }
}
