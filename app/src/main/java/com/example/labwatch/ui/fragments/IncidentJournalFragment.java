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
import com.example.labwatch.adapters.IncidentAdapter;
import com.example.labwatch.data.api.ApiClient;
import com.example.labwatch.data.models.Incident;
import com.google.android.material.snackbar.Snackbar;
import java.util.List;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// Журнал инцидентов: лента всех событий узлов из GET /incidents
public class IncidentJournalFragment extends Fragment {

    private static final long REFRESH_INTERVAL_MS = 30000; // Период обновления журнала

    private IncidentAdapter adapter;
    private TextView emptyText;

    private final Handler refreshHandler = new Handler(Looper.getMainLooper());

    // Runnable периодического обновления перезапускает сам себя
    private final Runnable refreshTask = new Runnable() {
        @Override
        public void run() {
            if (!isAdded()) return;
            loadJournal();
            refreshHandler.postDelayed(this, REFRESH_INTERVAL_MS);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_journal, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        RecyclerView recycler = view.findViewById(R.id.journalRecycler);
        recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new IncidentAdapter();
        recycler.setAdapter(adapter);

        emptyText = view.findViewById(R.id.journalEmpty);

        loadJournal();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshHandler.removeCallbacks(refreshTask);
        refreshTask.run();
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

    // Загрузка ленты инцидентов (GET /incidents)
    private void loadJournal() {
        ApiClient.getApi().listIncidents(50).enqueue(new Callback<List<Incident>>() {
            @Override
            public void onResponse(@NonNull Call<List<Incident>> call, @NonNull Response<List<Incident>> response) {
                if (!isAdded() || getView() == null) return;

                if (response.isSuccessful() && response.body() != null) {
                    adapter.setIncidents(response.body());
                    emptyText.setVisibility(response.body().isEmpty() ? View.VISIBLE : View.GONE);
                } else {
                    Toast.makeText(requireContext(), "Ошибка: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<List<Incident>> call, @NonNull Throwable t) {
                // Отказ приходит после таймаута сети, когда вью уже может быть разрушена
                if (!isAdded() || getView() == null) return;

                Snackbar.make(requireView(), "Нет связи с сервером", Snackbar.LENGTH_LONG)
                        .setAnchorView(requireActivity().findViewById(R.id.bottomNav))
                        .setAction("Повторить", v -> loadJournal())
                        .show();
            }
        });
    }
}
