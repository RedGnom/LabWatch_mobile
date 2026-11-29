package com.example.labwatch.data.models;

import com.google.gson.annotations.SerializedName;

// Инцидент узла (планируемый контракт GET /incidents — передать серверной части)
// kind: threshold — переход уровня параметра (заполняются param/from/to/value/threshold),
//       system    — системное событие (заполняется message, например watchdog-перезапуск)
public class Incident {
    @SerializedName("ts")        private String ts;        // момент события, ISO с таймзоной
    @SerializedName("node_id")   private String nodeId;
    @SerializedName("kind")      private String kind;      // threshold | system
    @SerializedName("param")     private String param;     // имя параметра (для threshold)
    @SerializedName("from")      private String from;      // прежний уровень: ok | warn | critical
    @SerializedName("to")        private String to;        // новый уровень
    @SerializedName("value")     private Double value;     // значение параметра на момент события
    @SerializedName("threshold") private Double threshold; // сработавший порог
    @SerializedName("message")   private String message;   // человекочитаемый текст (для system)

    public String getTs() { return ts; }
    public String getNodeId() { return nodeId; }
    public String getKind() { return kind; }
    public String getParam() { return param; }
    public String getFrom() { return from; }
    public String getTo() { return to; }
    public Double getValue() { return value; }
    public Double getThreshold() { return threshold; }
    public String getMessage() { return message; }
}
