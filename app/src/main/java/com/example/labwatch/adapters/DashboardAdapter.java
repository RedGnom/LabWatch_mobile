package com.example.labwatch.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.labwatch.R;
import com.example.labwatch.data.models.Node;
import com.example.labwatch.data.models.Telemetry;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Адаптер дашборда «Показатели»: строка = узел + его последняя телеметрия
public class DashboardAdapter extends RecyclerView.Adapter<DashboardAdapter.RowHolder> {

    // Строка дашборда: узел и последние известные метрики (null = данных ещё нет)
    public static class Row {
        public final String id;
        public final String name;
        public Double cpuTempC;
        public Double caseTempC;

        public Row(String id, String name) {
            this.id = id;
            this.name = name;
        }
    }

    // Клики по строке дашборда открывают экран узла
    public interface OnNodeClickListener {
        void onNodeClick(String nodeId);
    }

    private final List<Row> rows = new ArrayList<>();
    private final OnNodeClickListener listener;

    public DashboardAdapter(OnNodeClickListener listener) {
        this.listener = listener;
    }

    // Обновление состава узлов (GET /nodes); уже загруженная телеметрия сохраняется
    public void setNodes(List<Node> nodes) {
        List<Row> updated = new ArrayList<>();
        for (Node n : nodes) {
            Row existing = findRow(n.getId());
            updated.add(existing != null ? existing : new Row(n.getId(), n.getDisplayName()));
        }
        rows.clear();
        rows.addAll(updated);
        notifyDataSetChanged();
    }

    // Обновление метрик конкретного узла (GET /nodes/{id}/latest)
    public void updateTelemetry(String nodeId, Telemetry t) {
        Row row = findRow(nodeId);
        if (row == null) return;
        row.cpuTempC = t.getCpuTempC();
        row.caseTempC = t.getCaseTempC();
        notifyDataSetChanged();
    }

    private Row findRow(String nodeId) {
        for (Row r : rows) {
            if (r.id.equals(nodeId)) return r;
        }
        return null;
    }

    @NonNull
    @Override
    public RowHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_node_status, parent, false);
        return new RowHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RowHolder holder, int position) {
        Row row = rows.get(position);

        holder.name.setText(row.name);

        if (row.cpuTempC != null) {
            holder.values.setText(String.format(Locale.getDefault(),
                    "CPU %.1f °C · Корпус %.1f °C", row.cpuTempC, row.caseTempC));
            holder.status.setText("Онлайн");
            holder.status.setTextColor(0xFF2E7D32); // зелёный
        } else {
            holder.values.setText("Нет данных: дождитесь первой телеметрии узла");
            holder.status.setText("Нет данных");
            holder.status.setTextColor(0xFF9E9E9E); // серый
        }

        holder.itemView.setOnClickListener(v -> listener.onNodeClick(row.id));
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }

    // Строка дашборда: иконка, имя, значения и статус
    static class RowHolder extends RecyclerView.ViewHolder {
        final TextView name;
        final TextView values;
        final TextView status;

        RowHolder(View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.statusName);
            values = itemView.findViewById(R.id.statusValues);
            status = itemView.findViewById(R.id.statusState);
        }
    }
}
