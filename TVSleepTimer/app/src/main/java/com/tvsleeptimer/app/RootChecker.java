package com.tvsleeptimer.app;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public final class RootChecker {

    public enum Status {
        GRANTED,
        DENIED_OR_PENDING,
        NOT_FOUND
    }

    public static final class RootResult {
        public final Status status;
        public final String suPath;
        public final String details;

        public RootResult(Status status, String suPath, String details) {
            this.status = status;
            this.suPath = suPath;
            this.details = details;
        }

        public boolean isGranted() {
            return status == Status.GRANTED;
        }
    }

    private static final String[] SU_PATHS = {
            "/system/bin/su",
            "/system/xbin/su",
            "/sbin/su",
            "/su/bin/su",
            "/vendor/bin/su",
            "/system/sd/xbin/su",
            "/data/local/xbin/su",
            "/data/local/bin/su",
            "/data/local/su",
            "/magisk/.core/bin/su"
    };

    private RootChecker() {}

    public static String findSuBinary() {
        for (String path : SU_PATHS) {
            try {
                File f = new File(path);
                if (f.exists()) {
                    return path;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    public static RootResult check() {
        String suPath = findSuBinary();
        ExecResult idResult = execWithTimeout(new String[]{"su", "-c", "id"}, 3500);
        if (idResult.exitCode == 0 && idResult.output != null && idResult.output.contains("uid=0")) {
            String pathInfo = suPath != null ? suPath : "su (в PATH)";
            return new RootResult(
                    Status.GRANTED,
                    pathInfo,
                    "Root активен (uid=0, " + pathInfo + "). Будет использоваться эмуляция кнопки питания пульта."
            );
        }

        if (suPath != null) {
            String reason = idResult.timedOut
                    ? "таймаут ожидания подтверждения"
                    : "доступ не выдан";
            return new RootResult(
                    Status.DENIED_OR_PENDING,
                    suPath,
                    "Найден " + suPath + ", но " + reason + ". Можно работать без Root через права ниже."
            );
        }

        return new RootResult(
                Status.NOT_FOUND,
                null,
                "Root-права на приставке не найдены. Включите «Администратор устройства» или «Спец. возможности»."
        );
    }

    public static boolean execRootCommand(String command) {
        ExecResult res = execWithTimeout(new String[]{"su", "-c", command}, 4000);
        return res.exitCode == 0;
    }

    private static final class ExecResult {
        final int exitCode;
        final String output;
        final boolean timedOut;

        ExecResult(int exitCode, String output, boolean timedOut) {
            this.exitCode = exitCode;
            this.output = output;
            this.timedOut = timedOut;
        }
    }

    private static ExecResult execWithTimeout(final String[] cmd, long timeoutMs) {
        Process process = null;
        try {
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            process = pb.start();
            final Process proc = process;

            final AtomicReference<String> outputRef = new AtomicReference<>("");
            final AtomicBoolean finished = new AtomicBoolean(false);
            final AtomicReference<Integer> exitCodeRef = new AtomicReference<>(-1);

            Thread reader = new Thread(() -> {
                StringBuilder sb = new StringBuilder();
                try (BufferedReader br = new BufferedReader(new InputStreamReader(proc.getInputStream()))) {
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line).append('\n');
                    }
                } catch (Throwable ignored) {
                }
                outputRef.set(sb.toString().trim());
                try {
                    exitCodeRef.set(proc.waitFor());
                } catch (InterruptedException ignored) {
                } finally {
                    finished.set(true);
                }
            });
            reader.start();
            reader.join(timeoutMs);

            if (!finished.get()) {
                try {
                    proc.destroy();
                } catch (Throwable ignored) {
                }
                reader.interrupt();
                return new ExecResult(-1, outputRef.get(), true);
            }
            return new ExecResult(exitCodeRef.get(), outputRef.get(), false);
        } catch (Throwable e) {
            if (process != null) {
                try {
                    process.destroy();
                } catch (Throwable ignored) {
                }
            }
            return new ExecResult(-1, e.getMessage(), false);
        }
    }
}
