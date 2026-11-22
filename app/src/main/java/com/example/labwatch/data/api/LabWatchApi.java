package com.example.labwatch.data.api;
import com.example.labwatch.data.models.Command;
import com.example.labwatch.data.models.CommandCreate;
import com.example.labwatch.data.models.NodesResponse;
import com.example.labwatch.data.models.Telemetry;
import com.example.labwatch.data.models.TelemetryHistory;

import java.util.List;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface LabWatchApi {

    @GET("nodes")
    Call<NodesResponse> fetchNodes();

    // Последняя телеметрия узла
    @GET("nodes/{id}/latest")
    Call<Telemetry> fetchLatest(@Path("id") String nodeId);

    // История телеметрии узла
    @GET("nodes/{id}/history")
    Call<TelemetryHistory> fetchHistory(@Path("id") String nodeId);

    // Создание команды узлу (fan_on | fan_off | restart | set_mode | set_thresholds)
    @POST("nodes/{id}/commands")
    Call<Command> createCommand(@Path("id") String nodeId, @Body CommandCreate body);

    // История команд узла (последние N, от новых к старым)
    @GET("nodes/{id}/commands")
    Call<List<Command>> listCommands(@Path("id") String nodeId, @Query("limit") int limit);

}
