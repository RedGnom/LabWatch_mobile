package com.example.labwatch.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.example.labwatch.R;
import com.example.labwatch.data.models.Incident;
import com.example.labwatch.data.models.Node;
import com.example.labwatch.util.TimeFormatUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// Адаптер журнала инцидентов: строка = событие узла (порог или системное)
public class IncidentAdapter extends RecyclerView.Adapter<IncidentAdapter.RowHolder> {

    private final List<Incident> incidents = new ArrayList<>();

    // Полная замена ленты (от новых к старым, как отдаёт сервер)
    public void setIncidents(List<Incident> newIncidents) {
        incidents.clear();
        incidents.addAll(newIncidents);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public RowHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_incident, parent, false);
        return new RowHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull RowHolder holder, int position) {
        Incident i = incidents.get(position);

        holder.node.setText(new Node(i.getNodeId()).getDisplayName());
        holder.time.setText(TimeFormatUtil.parseToDateTime(i.getTs()) != null
                ? TimeFormatUtil.parseToDateTime(i.getTs()) : "");

        if ("system".equals(i.getKind())) {
            // Системное событие (watchdog и т.п.)
            holder.text.setText(i.getMessage() != null ? i.getMessage() : "Системное событие");
            holder.kind.setText("Событие");
            holder.kind.setTextColor(0xFF1565C0); // синий
        } else {
            // Пороговый инцидент: параметр, переход уровня, значение и порог
            holder.text.setText(String.format(Locale.getDefault(), "%s: %s → %s (%s)",
                    i.getParam() != null ? i.getParam() : "?",
                    i.getFrom() != null ? i.getFrom() : "?",
                    i.getTo() != null ? i.getTo() : "?",
                    i.getValue() != null ? String.valueOf(i.getValue()) : "?"));
            holder.kind.setText("Порог");
            holder.kind.setTextColor(levelColor(i.getTo()));
        }
    }

    // Цвет бейджа по итоговому уровню
    private int levelColor(String level) {
        if ("critical".equals(level)) return 0xFFC62828;   // красный
        if ("warn".equals(level)) return 0xFFEF6C00;       // оранжевый
        return 0xFF2E7D32;                                 // ok — зелёный (возврат в норму)
    }

    @Override
    public int getItemCount() {
        return incidents.size();
    }

    // Строка журнала: узел, время, текст события и тип
    static class RowHolder extends RecyclerView.ViewHolder {
        final TextView node;
        final TextView time;
        final TextView text;
        final TextView kind;

        RowHolder(View itemView) {
            super(itemView);
            node = itemView.findViewById(R.id.incidentNode);
            time = itemView.findViewById(R.id.incidentTime);
            text = itemView.findViewById(R.id.incidentText);
            kind = itemView.findViewById(R.id.incidentKind);
        }
    }
}
