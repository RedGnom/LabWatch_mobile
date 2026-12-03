package com.example.labwatch.ui.fragments;

import android.graphics.Color;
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
import com.example.labwatch.R;
import com.example.labwatch.data.api.ApiClient;
import com.example.labwatch.data.models.Command;
import com.example.labwatch.data.models.CommandCreate;
import com.example.labwatch.data.models.Node;
import com.example.labwatch.data.models.Telemetry;
import com.example.labwatch.data.models.TelemetryHistory;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.ValueFormatter;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.snackbar.Snackbar;
import com.example.labwatch.util.TimeFormatUtil;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

// Экран узла: график телеметрии (история + поллинг latest) и значения метрик
public class NodeDetailFragment extends Fragment {

    private static final String ARG_NODE_ID = "node_id";
    private static final long POLL_INTERVAL_MS = 5000; // Период опроса latest
    private static final int MAX_POINTS = 30;          // Окно графика, последние замеры

    // Цвета линий: CPU и корпус
    private static final int COLOR_CPU = 0xFF1E6BFF;
    private static final int COLOR_CASE = 0xFFF57C00;

    private String nodeId;
    private TextView cpuTempText;
    private TextView caseTempText;
    private TextView humidityText;
    private TextView currentText;
    private TextView voltageText;
    private TextView fanRpmText;
    private TextView receivedAtText;
    private LineChart telemetryChart;

    // Буфер точек графика (ограниченное окно) и подписи времени к ним
    private final List<Telemetry> points = new ArrayList<>();
    private final List<String> timeLabels = new ArrayList<>();

    private final Handler pollHandler = new Handler(Looper.getMainLooper());
    private boolean chartReady = false;

    // Runnable периодического опроса перезапускает сам себя
    private final Runnable pollTask = new Runnable() {
        @Override
        public void run() {
            if (nodeId == null) return;
            fetchLatest(false);
            pollHandler.postDelayed(this, POLL_INTERVAL_MS);
        }
    };

    // Создание фрагмента с id узла через Arguments
    public static NodeDetailFragment newInstance(String nodeId) {
        NodeDetailFragment fragment = new NodeDetailFragment();
        Bundle args = new Bundle();
        args.putString(ARG_NODE_ID, nodeId);
        fragment.setArguments(args);
        return fragment;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_node_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        nodeId = getArguments() != null ? getArguments().getString(ARG_NODE_ID) : null;
        if (nodeId == null) {
            Toast.makeText(requireContext(), "Узел не выбран", Toast.LENGTH_SHORT).show();
            return;
        }

        TextView title = view.findViewById(R.id.nodeDetailTitle);
        title.setText(new Node(nodeId).getDisplayName());

        cpuTempText = view.findViewById(R.id.cpuTempValue);
        caseTempText = view.findViewById(R.id.caseTempValue);
        humidityText = view.findViewById(R.id.humidityValue);
        currentText = view.findViewById(R.id.currentValue);
        voltageText = view.findViewById(R.id.voltageValue);
        fanRpmText = view.findViewById(R.id.fanRpmValue);
        receivedAtText = view.findViewById(R.id.receivedAtText);
        telemetryChart = view.findViewById(R.id.telemetryChart);

        // Кнопки управления: вентилятор и перезагрузка
        view.findViewById(R.id.fanOnButton).setOnClickListener(v -> sendCommand("fan_on"));
        view.findViewById(R.id.fanOffButton).setOnClickListener(v -> sendCommand("fan_off"));
        view.findViewById(R.id.rebootButton).setOnClickListener(v -> confirmReboot());
        view.findViewById(R.id.thresholdsButton).setOnClickListener(v -> openThresholds());

        setupChart();

        // История сеет график, latest заполняет таблицу метрик
        loadHistory();
        fetchLatest(true);
    }

    @Override
    public void onResume() {
        super.onResume();
        // Периодический опрос только пока экран на переднем плане
        if (chartReady) {
            pollHandler.removeCallbacks(pollTask);
            pollHandler.postDelayed(pollTask, POLL_INTERVAL_MS);
        }
    }

    @Override
    public void onPause() {
        pollHandler.removeCallbacks(pollTask);
        super.onPause();
    }

    @Override
    public void onDestroyView() {
        pollHandler.removeCallbacks(pollTask);
        super.onDestroyView();
    }

    // Настройка внешнего вида графика
    private void setupChart() {
        int textColor = MaterialColors.getColor(requireView(), com.google.android.material.R.attr.colorOnSurfaceVariant, Color.GRAY);
        int gridColor = MaterialColors.getColor(requireView(), com.google.android.material.R.attr.colorOutlineVariant, Color.LTGRAY);

        telemetryChart.getDescription().setEnabled(false);

        XAxis xAxis = telemetryChart.getXAxis();
        xAxis.setDrawGridLines(false);
        xAxis.setTextColor(textColor);
        xAxis.setTextSize(15f); // дефолт ~10f — укрупнено для читаемости
        xAxis.setGranularity(1f);
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setAxisMinimum(0f);
        // Подпись по индексу замера — время берём из timeLabels
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float index) {
                int i = Math.round(index);
                if (i < 0 || i >= timeLabels.size()) return "";
                return timeLabels.get(i);
            }
        });

        telemetryChart.getAxisRight().setEnabled(false);
        telemetryChart.getAxisLeft().setAxisMinimum(0f);
        telemetryChart.getAxisLeft().setTextColor(textColor);
        telemetryChart.getAxisLeft().setTextSize(15f);
        telemetryChart.getAxisLeft().setGridColor(gridColor);

        telemetryChart.getLegend().setTextColor(textColor);
        telemetryChart.getLegend().setTextSize(16f);

        chartReady = true;
    }

    // История: сеет график начальными точками (только если буфер ещё пуст)
    private void loadHistory() {
        ApiClient.getApi().fetchHistory(nodeId).enqueue(new Callback<TelemetryHistory>() {
            @Override
            public void onResponse(@NonNull Call<TelemetryHistory> call, @NonNull Response<TelemetryHistory> response) {
                // isAdded() не спасает от вью на back stack: нужна и проверка getView()
                if (!isAdded() || getView() == null) return;

                TelemetryHistory history = response.body();
                if (response.isSuccessful() && history != null) {
                    // История заменяет буфер: ответ может прийти позже первого live-замера
                    // (гонка loadHistory/fetchLatest), и old guard points.isEmpty()
                    // молча выбрасывал всю историю
                    points.clear();
                    timeLabels.clear();
                    for (Telemetry t : history.getItems()) {
                        addPoint(t);
                    }
                    refreshChart();
                }
            }

            @Override
            public void onFailure(@NonNull Call<TelemetryHistory> call, @NonNull Throwable t) {
                // Отказ приходит после таймаута сети, когда вью уже может быть разрушена
                if (!isAdded() || getView() == null) return;

                Snackbar.make(requireView(), "Не удалось загрузить историю", Snackbar.LENGTH_LONG)
                        .setAnchorView(requireActivity().findViewById(R.id.bottomNav))
                        .setAction("Повторить", v -> loadHistory())
                        .show();
            }
        });
    }

    // Загрузка последней телеметрии (участвует и в первичном заполнении, и в поллинге)
    private void fetchLatest(boolean showToastOnError) {
        ApiClient.getApi().fetchLatest(nodeId).enqueue(new Callback<Telemetry>() {
            @Override
            public void onResponse(@NonNull Call<Telemetry> call, @NonNull Response<Telemetry> response) {
                if (!isAdded() || getView() == null) return;

                Telemetry t = response.body();
                if (response.isSuccessful() && t != null) {
                    cpuTempText.setText(String.format(Locale.getDefault(), "%.1f °C", t.getCpuTempC()));
                    caseTempText.setText(String.format(Locale.getDefault(), "%.1f °C", t.getCaseTempC()));
                    humidityText.setText(String.format(Locale.getDefault(), "%.1f %%", t.getHumidityPct()));
                    currentText.setText(String.format(Locale.getDefault(), "%.2f А", t.getCurrentA()));
                    voltageText.setText(String.format(Locale.getDefault(), "%.2f В", t.getVoltageV()));
                    fanRpmText.setText(String.format(Locale.getDefault(), "%d об/мин", t.getFanRpm()));
                    receivedAtText.setText("Обновлено: " + t.getReceivedAt());

                    if (chartReady) {
                        addPoint(t);
                        refreshChart();
                    }
                } else if (showToastOnError) {
                    // При поллинге не сыпем тост на каждый неуспех
                    Toast.makeText(requireContext(), "Ошибка: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Telemetry> call, @NonNull Throwable t) {
                // Отказ приходит после таймаута сети, когда вью уже может быть разрушена
                if (!isAdded() || getView() == null) return;

                // Цикл опроса продолжается сам — «Повторить» просто пробует сейчас
                Snackbar.make(requireView(), "Нет связи с сервером", Snackbar.LENGTH_LONG)
                        .setAnchorView(requireActivity().findViewById(R.id.bottomNav))
                        .setAction("Повторить", v -> {
                            if (isAdded() && nodeId != null) fetchLatest(true);
                        })
                        .show();
            }
        });
    }

    // Отправка команды узлу (fan_on | fan_off | restart); результат узел подтвердит через ack
    private void sendCommand(String type) {
        if (nodeId == null) return;
        ApiClient.getApi().createCommand(nodeId, new CommandCreate(type)).enqueue(new Callback<Command>() {
            @Override
            public void onResponse(@NonNull Call<Command> call, @NonNull Response<Command> response) {
                if (!isAdded() || getView() == null) return;

                if (response.isSuccessful()) {
                    Toast.makeText(requireContext(), "Команда \"" + type + "\" отправлена", Toast.LENGTH_SHORT).show();
                } else if (response.code() == 404) {
                    // Сервер возвращает 404, если узел ещё не прислал телеметрию
                    Toast.makeText(requireContext(), "Узел неизвестен серверу: нет телеметрии", Toast.LENGTH_LONG).show();
                } else {
                    Toast.makeText(requireContext(), "Ошибка: " + response.code(), Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(@NonNull Call<Command> call, @NonNull Throwable t) {
                if (!isAdded() || getView() == null) return;
                Toast.makeText(requireContext(), "Нет связи с сервером", Toast.LENGTH_SHORT).show();
            }
        });
    }

    // Перезагрузка — разрушительная операция, требуется подтверждение
    private void confirmReboot() {
        if (nodeId == null) return;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Перезагрузка узла")
                .setMessage("Отправить команду перезагрузки для " + new Node(nodeId).getDisplayName() + "?")
                .setPositiveButton("Перезагрузить", (d, w) -> sendCommand("restart"))
                .setNegativeButton("Отмена", null)
                .show();
    }

    // Переход к экрану настройки порогов узла (GET/PUT nodes/:id/config)
    private void openThresholds() {
        if (nodeId == null) return;
        requireActivity().getSupportFragmentManager().beginTransaction()
                .replace(R.id.contentContainer, ThresholdsFragment.newInstance(nodeId))
                .addToBackStack(null)
                .commit();
    }

    // Добавление точки в буфер с обрезкой окна
    private void addPoint(Telemetry t) {
        points.add(t);
        timeLabels.add(formatTime(t.getReceivedAt()));
        if (points.size() > MAX_POINTS) {
            points.remove(0);
            timeLabels.remove(0);
        }
    }

    private void refreshChart() {
        List<Entry> cpuEntries = new ArrayList<>();
        List<Entry> caseEntries = new ArrayList<>();
        for (int i = 0; i < points.size(); i++) {
            Telemetry t = points.get(i);
            cpuEntries.add(new Entry(i, (float) t.getCpuTempC()));
            caseEntries.add(new Entry(i, (float) t.getCaseTempC()));
        }

        LineDataSet cpuSet = new LineDataSet(cpuEntries, "CPU, °C");
        cpuSet.setColor(COLOR_CPU);
        cpuSet.setDrawCircles(false);
        cpuSet.setDrawValues(false);
        cpuSet.setLineWidth(2f);

        LineDataSet caseSet = new LineDataSet(caseEntries, "Корпус, °C");
        caseSet.setColor(COLOR_CASE);
        caseSet.setDrawCircles(false);
        caseSet.setDrawValues(false);
        caseSet.setLineWidth(2f);

        LineData data = new LineData(cpuSet, caseSet);
        telemetryChart.setData(data);

        // Подписи оси X: показываем не все, а каждые step-ую точку
        int n = points.size();
        telemetryChart.getXAxis().setAxisMaximum(Math.max(0, n - 1));
        int shown = 6;
        int step = Math.max(1, (n + shown - 1) / shown);
        XAxis xAxis = telemetryChart.getXAxis();
        // Прячем сликом неактуальные подписи: fmt сам вернёт "" за границей буфера
        int finalStep = step;
        xAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getFormattedValue(float index) {
                int i = Math.round(index);
                if (i < 0 || i >= timeLabels.size()) return "";
                if (i != 0 && i != n - 1 && i % finalStep != 0) return "";
                return timeLabels.get(i);
            }
        });

        telemetryChart.invalidate();
    }

    // Подпись времени: клавшийся в received_at формат может быть любым — парсим по-ступенчато, иначе время получения
    private String formatTime(@Nullable String raw) {
        String parsed = TimeFormatUtil.parseToTime(raw);
        if (parsed != null) return parsed;
        SimpleDateFormat out = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
        return out.format(new java.util.Date());
    }
}
