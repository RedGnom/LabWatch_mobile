package com.example.labwatch.data.models;

import com.google.gson.annotations.SerializedName;
import java.util.Map;

// Отправка команд на узлы
public class CommandCreate {
    // fan_on | fan_off | restart | set_mode | set_thresholds
    @SerializedName("type")    private String type;
    @SerializedName("payload") private Map<String, Object> payload;

    public CommandCreate(String type) {
        this.type = type;
    }

    public CommandCreate(String type, Map<String, Object> payload) {
        this.type = type;
        this.payload = payload;
    }
}
