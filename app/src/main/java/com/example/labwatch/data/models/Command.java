package com.example.labwatch.data.models;

import com.google.gson.annotations.SerializedName;
import java.util.Map;

// Команда узлу (GET/POST nodes/:id/commands)
public class Command {
    @SerializedName("id")         private int id;
    @SerializedName("node_id")    private String nodeId;
    @SerializedName("type")       private String type;
    @SerializedName("payload")    private Map<String, Object> payload;
    @SerializedName("status")     private String status;      // pending | in_progress | done | failed
    @SerializedName("result")     private String result;
    @SerializedName("created_at") private String createdAt;
    @SerializedName("claimed_at") private String claimedAt;
    @SerializedName("done_at")    private String doneAt;

    public int getId() { return id; }
    public String getNodeId() { return nodeId; }
    public String getType() { return type; }
    public Map<String, Object> getPayload() { return payload; }
    public String getStatus() { return status; }
    public String getResult() { return result; }
    public String getCreatedAt() { return createdAt; }
}
