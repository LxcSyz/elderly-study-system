package com.elderly.util;

import com.elderly.config.SparkConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class TaskRunnerSnapshotTest {
    @TempDir Path dir;
    @Test void batchExportsOnceAndReusesSameInputForEveryTask() throws Exception {
        SparkCsvExporter exporter = mock(SparkCsvExporter.class);
        YarnSubmitUtil yarn = mock(YarnSubmitUtil.class);
        Path input = dir.resolve("11111111-1111-1111-1111-111111111111/in");
        Path tsv = dir.resolve("empty.tsv"); Files.writeString(tsv, "study_date\tstudy_count\tstudy_duration_min\n");
        when(exporter.export()).thenReturn(input);
        when(yarn.submitSnapshot(eq("study_trend"), anyList(), eq(input))).thenReturn(Map.of("study_trend", tsv));
        TaskRunner runner = new TaskRunner(new SparkConfig(), exporter, yarn);
        runner.withSnapshot(() -> {
            runner.runTask("study_trend"); runner.runTask("study_trend");
            assertEquals(input.getParent().getFileName().toString(), runner.snapshotId());
            return null;
        });
        verify(exporter, times(1)).export();
        verify(yarn, times(2)).submitSnapshot(eq("study_trend"), anyList(), eq(input));
        assertEquals("", runner.snapshotId());
        assertThrows(IllegalStateException.class, () -> runner.withSnapshot(() -> { throw new IllegalStateException("test"); }));
        assertEquals("", runner.snapshotId());
    }
    @Test void snapshotScriptDoesNotReadJdbcOrDeleteSharedInputs() {
        SparkConfig config = new SparkConfig(); config.getYarn().setJdbcUrl("should-not-appear");
        YarnSubmitUtil yarn = new YarnSubmitUtil(config);
        String script = yarn.buildRemoteScript("text_classify", List.of("text_classify", "text_classify_metrics"), false,
                "/root/spark-apps/runs/11111111-1111-1111-1111-111111111111",
                "hdfs://hadoop101:9000/user/root/spark-apps/runs/11111111-1111-1111-1111-111111111111");
        assertFalse(script.contains("--jdbc-url")); assertFalse(script.contains("dfs -rm"));
        assertFalse(script.contains("rm -f")); assertFalse(script.contains("safemode leave"));
        assertTrue(script.contains("text_classify_metrics/part-*"));
        assertTrue(script.contains("--conf spark.eventLog.enabled=true"));
        assertFalse(script.contains("spark.eventLog.dir=")); // 使用集群与History Server约定的目录
    }
}
