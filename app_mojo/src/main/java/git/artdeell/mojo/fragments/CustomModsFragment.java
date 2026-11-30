package git.artdeell.mojo.fragments;

import android.app.AlertDialog;
import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.MojoApplication;
import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;
import git.artdeell.mojo.utils.DownloadUtils;
import git.artdeell.mojo.utils.FileUtils;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.jar.JarFile;

/** Local prototype for installing user-provided JAR files into the selected instance. */
public class CustomModsFragment extends Fragment {
    public static final String TAG = "CustomModsFragment";

    private static final ModEntry[] MODS = new ModEntry[] {
                new ModEntry("Montana Client", R.string.custom_mods_meteor_description,
                        "montana-1.0.0-obf.jar", "https://github.com/v55954363-max/Mobilelauncher/raw/v3_openjdk/montana-1.0.0-obf.jar"),                  
                new ModEntry("Daamky DLC", R.string.custom_mods_freecam_description,
                        "daamkydlc.jar", "https://github.com/v55954363-max/Mobilelauncher/releases/download/1.0.1.0/daamkydlc.jar"),
                            new ModEntry("Fabric API 1.21.11", R.string.custom_mods_xray_description,
                                    "fabric-api-0.141.6-1.21.11.4.1.jar", "https://github.com/v55954363-max/Mobilelauncher/releases/download/1.0.1.0/fabric-api-0.141.6-1.21.11.4.1.jar"),

            new ModEntry("Fullbright", R.string.custom_mods_fullbright_description,
                    "fullbright.jar", "https://example.com")
    };

    public CustomModsFragment() {
        super(R.layout.fragment_custom_mods);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        LinearLayout container = view.findViewById(R.id.custom_mods_container);
        LayoutInflater inflater = LayoutInflater.from(requireContext());

        for (ModEntry entry : MODS) {
            View item = inflater.inflate(R.layout.item_custom_jar, container, false);
            TextView name = item.findViewById(R.id.custom_jar_name);
            TextView description = item.findViewById(R.id.custom_jar_description);
            Button action = item.findViewById(R.id.custom_jar_action);

            name.setText(entry.name);
            description.setText(entry.descriptionRes);
            action.setTag(entry.fileName);
            updateActionButton(action, getTargetFile(entry));
            action.setOnClickListener(v -> onModAction(entry, action));
            container.addView(item);
        }
    }

    private File getTargetFile(ModEntry entry) {
        Instance instance = Instances.loadSelectedInstance();
        if (instance == null) return null;
        return new File(new File(instance.getGameDirectory(), "mods"), entry.fileName);
    }

    private void updateActionButton(Button button, File target) {
        if (target != null && target.isFile()) {
            button.setText(R.string.custom_mods_remove);
        } else {
            button.setText(R.string.custom_mods_install);
        }
    }

    private void onModAction(ModEntry entry, Button button) {
        Instance instance = Instances.loadSelectedInstance();
        if (instance == null) {
            Toast.makeText(requireContext(), R.string.no_instance, Toast.LENGTH_LONG).show();
            return;
        }

        File modsDirectory = new File(instance.getGameDirectory(), "mods");
        File target = new File(modsDirectory, entry.fileName);
        if (target.isFile()) {
            new AlertDialog.Builder(requireContext())
                    .setTitle(R.string.custom_mods_remove_title)
                    .setMessage(getString(R.string.custom_mods_remove_confirm, entry.name))
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.custom_mods_remove, (dialog, which) -> removeMod(target, button))
                    .show();
            return;
        }

        if ("https://example.com".equals(entry.url)) {
            Toast.makeText(requireContext(), R.string.custom_mods_replace_placeholder, Toast.LENGTH_LONG).show();
            return;
        }

        try {
            URL parsedUrl = new URL(entry.url);
            String protocol = parsedUrl.getProtocol();
            if (!"https".equalsIgnoreCase(protocol) && !"http".equalsIgnoreCase(protocol)) {
                throw new IOException("Only HTTP(S) download links are supported");
            }
        } catch (Exception e) {
            Toast.makeText(requireContext(), R.string.custom_mods_invalid_url, Toast.LENGTH_LONG).show();
            return;
        }

        button.setEnabled(false);
        Context appContext = requireContext().getApplicationContext();
        MojoApplication.sExecutorService.execute(() -> {
            File temporary = new File(modsDirectory, entry.fileName + ".download");
            try {
                FileUtils.ensureDirectory(modsDirectory);
                DownloadUtils.downloadFile(entry.url, temporary);
                verifyJar(temporary);
                if (target.exists() && !target.delete()) {
                    throw new IOException("Unable to replace existing mod file");
                }
                if (!temporary.renameTo(target)) {
                    throw new IOException("Unable to move downloaded JAR into mods folder");
                }
                Tools.runOnUiThread(() -> {
                    if (!isAdded()) return;
                    button.setEnabled(true);
                    updateActionButton(button, target);
                    Toast.makeText(appContext, R.string.custom_mods_install_success, Toast.LENGTH_LONG).show();
                });
            } catch (Exception e) {
                temporary.delete();
                Tools.runOnUiThread(() -> {
                    if (!isAdded()) return;
                    button.setEnabled(true);
                    Toast.makeText(appContext,
                            getString(R.string.custom_mods_install_failed, e.getMessage()),
                            Toast.LENGTH_LONG).show();
                });
            }
        });
    }

    private void removeMod(File target, Button button) {
        if (!target.delete()) {
            Toast.makeText(requireContext(), R.string.custom_mods_remove_failed, Toast.LENGTH_LONG).show();
            return;
        }
        updateActionButton(button, target);
        Toast.makeText(requireContext(), R.string.custom_mods_remove_success, Toast.LENGTH_SHORT).show();
    }

    private static void verifyJar(File file) throws IOException {
        try (JarFile jarFile = new JarFile(file)) {
            if (!jarFile.entries().hasMoreElements()) {
                throw new IOException("The downloaded file is an empty JAR");
            }
        }
    }

    private static final class ModEntry {
        final String name;
        final int descriptionRes;
        final String fileName;
        final String url;

        ModEntry(String name, int descriptionRes, String fileName, String url) {
            this.name = name;
            this.descriptionRes = descriptionRes;
            this.fileName = fileName;
            this.url = url;
        }
    }
}
