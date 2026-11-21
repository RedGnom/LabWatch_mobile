package com.example.labwatch.data.models;

import com.google.gson.annotations.SerializedName;
import java.util.Collections;
import java.util.List;

// История телеметрии узла (GET nodes/:id/history)
public class TelemetryHistory {
    @SerializedName("node_id") private String nodeId;
    @SerializedName("items")   private List<Telemetry> items;

    // Метод для тестов
    public TelemetryHistory(List<Telemetry> items) {
        this.items = items;
    }

    public String getNodeId() { return nodeId; }

    public List<Telemetry> getItems() {
        return items != null ? items : Collections.emptyList();
    }
}
