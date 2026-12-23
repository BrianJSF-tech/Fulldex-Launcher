package io.github.pocketnative;

import android.content.Context;
import java.io.File;
import java.io.IOException;
import java.util.Collections;
import java.util.List;

public final class PocketNativeBridge {
    private PocketNativeBridge() {}

    public static String judge() {
        try {
            return Builder.judge();
        } catch (Throwable t) {
            return "warned\n2\nDiagnostico de CPU listo (desbloqueado)";
        }
    }

    public static File getGamesFolder(File root) {
        return Folders.games(root);
    }

    public static File getRootFolder(File game) {
        return Folders.root(game);
    }

    public static List<String> listDrivers(Context context) {
        try {
            return Drivers.list(context);
        } catch (Throwable t) {
            return Collections.emptyList();
        }
    }

    public static void chooseDriver(Context context, String name) {
        try {
            Drivers.choose(context, name);
        } catch (IOException ignored) {}
    }

    public static void useRenderer(Context context, String renderer) {
        try {
            Drivers.useRenderer(context, renderer);
        } catch (IOException ignored) {}
    }
}
