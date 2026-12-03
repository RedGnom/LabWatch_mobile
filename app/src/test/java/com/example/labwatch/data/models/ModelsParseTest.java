package com.example.labwatch.data.models;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import org.junit.Test;

// Разбор серверных JSON в DTO через Gson (формы — по схемам FastAPI и мокам Mockoon)
public class ModelsParseTest {

    private final Gson gson = new Gson();

    @Test
    public void nodesResponse_parsesList() {
        NodesResponse r = gson.fromJson("{\"nodes\": [\"node-01\", \"node-02\"]}", NodesResponse.class);
        assertEquals(2, r.getNodeIds().size());
        assertEquals("node-01", r.getNodeIds().get(0));
    }

    @Test
    public void nodesResponse_nullNodesGivesEmptyList() {
        NodesResponse r = gson.fromJson("{\"nodes\": null}", NodesResponse.class);
        assertNotNull(r.getNodeIds());
        assertTrue(r.getNodeIds().isEmpty());
    }

    @Test
    public void telemetry_parsesServerShape() {
        String json = "{\"node_id\": \"node-01\", \"cpu_temp_c\": 45.48, \"case_temp_c\": 29.53,"
                + " \"humidity_pct\": 39.55, \"current_a\": 1.41, \"voltage_v\": 12.12,"
                + " \"fan_rpm\": 0, \"received_at\": \"2026-11-22T20:52:37.613+05:00\"}";
        Telemetry t = gson.fromJson(json, Telemetry.class);
        assertEquals("node-01", t.getNodeId());
        assertEquals(45.48, t.getCpuTempC(), 1e-9);
        assertEquals(29.53, t.getCaseTempC(), 1e-9);
        assertEquals(39.55, t.getHumidityPct(), 1e-9);
        assertEquals(1.41, t.getCurrentA(), 1e-9);
        assertEquals(12.12, t.getVoltageV(), 1e-9);
        assertEquals(0, t.getFanRpm());
        assertEquals("2026-11-22T20:52:37.613+05:00", t.getReceivedAt());
    }

    @Test
    public void telemetryHistory_parsesItems() {
        String json = "{\"node_id\": \"node-01\", \"items\": ["
                + "{\"node_id\": \"node-01\", \"cpu_temp_c\": 45.48, \"case_temp_c\": 29.53, \"humidity_pct\": 39.55, \"current_a\": 1.41, \"voltage_v\": 12.12, \"fan_rpm\": 0, \"received_at\": \"a\"},"
                + "{\"node_id\": \"node-01\", \"cpu_temp_c\": 46.03, \"case_temp_c\": 30.10, \"humidity_pct\": 38.72, \"current_a\": 1.42, \"voltage_v\": 12.08, \"fan_rpm\": 0, \"received_at\": \"b\"}]}";
        TelemetryHistory h = gson.fromJson(json, TelemetryHistory.class);
        assertEquals("node-01", h.getNodeId());
        assertEquals(2, h.getItems().size());
        assertEquals("a", h.getItems().get(0).getReceivedAt()); // порядок как у сервера (старые -> новые)
        assertEquals("b", h.getItems().get(1).getReceivedAt());
    }

    @Test
    public void telemetryHistory_missingItemsGivesEmptyList() {
        TelemetryHistory h = gson.fromJson("{\"node_id\": \"node-01\"}", TelemetryHistory.class);
        assertNotNull(h.getItems());
        assertTrue(h.getItems().isEmpty());
    }

    @Test
    public void nodeConfig_parsesThresholdsMap() {
        String json = "{\"node_id\": \"node-01\", \"mode\": \"auto\","
                + " \"thresholds\": {\"cpu_temp_c\": {\"warn\": 70.0, \"critical\": 85.0},"
                + " \"voltage_v\": {\"min\": 11.5, \"max\": 12.8}, \"fan_rpm\": {\"max\": 3000.0}},"
                + " \"fan_on_at_cpu_temp_c\": 75.0, \"fan_off_at_cpu_temp_c\": 60.0,"
                + " \"config_version\": 7, \"updated_at\": \"2026-11-22T20:37:00+05:00\"}";
        NodeConfig c = gson.fromJson(json, NodeConfig.class);
        assertEquals("auto", c.getMode());
        assertEquals(70.0, c.getThresholds().get("cpu_temp_c").get("warn"), 1e-9);
        assertEquals(85.0, c.getThresholds().get("cpu_temp_c").get("critical"), 1e-9);
        assertEquals(11.5, c.getThresholds().get("voltage_v").get("min"), 1e-9);
        assertEquals(3000.0, c.getThresholds().get("fan_rpm").get("max"), 1e-9);
        assertEquals(75.0, c.getFanOnAtCpuTempC(), 1e-9);
        assertEquals(60.0, c.getFanOffAtCpuTempC(), 1e-9);
        assertEquals(7, c.getConfigVersion());
    }

    @Test
    public void nodeConfig_nullThresholdsTolerated() {
        // Реальный сервер до первой установки порогов отдаёт thresholds: null
        NodeConfig c = gson.fromJson("{\"node_id\": \"node-01\", \"mode\": \"auto\", \"thresholds\": null}", NodeConfig.class);
        assertNull(c.getThresholds());
    }

    @Test
    public void command_parsesOutShape() {
        String json = "{\"id\": 42, \"node_id\": \"node-01\", \"type\": \"fan_on\", \"payload\": null,"
                + " \"status\": \"done\", \"result\": \"fan turned on\","
                + " \"created_at\": \"2026-11-22T19:36:44+05:00\", \"claimed_at\": null, \"done_at\": null}";
        Command c = gson.fromJson(json, Command.class);
        assertEquals(42, c.getId());
        assertEquals("node-01", c.getNodeId());
        assertEquals("fan_on", c.getType());
        assertNull(c.getPayload());
        assertEquals("done", c.getStatus());
        assertEquals("fan turned on", c.getResult());
    }
}
