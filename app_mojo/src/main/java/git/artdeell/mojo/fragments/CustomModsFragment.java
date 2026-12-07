
package git.artdeell.mojo.fragments;

import android.database.Cursor;
import android.net.Uri;
import android.os.*;
import android.provider.OpenableColumns;
import android.view.*;
import android.widget.*;
import androidx.annotation.*;
import androidx.fragment.app.Fragment;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import com.kdt.mcgui.LauncherMenuButton;
import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;
import java.io.*;
import java.net.*;
import java.util.concurrent.*;
import java.util.jar.JarFile;

public class CustomModsFragment extends Fragment {

        public static final String TAG = "CustomModsFragment";
            private static final String BASE =
                    "https://github.com/v55954363-max/Mobilelauncher/releases/download/";

                        private LinearLayout list;
                            private ExecutorService executor;
                                private final Handler handler = new Handler(Looper.getMainLooper());

                                    private final ActivityResultLauncher<String[]> picker =
                                            registerForActivityResult(
                                                            new ActivityResultContracts.OpenDocument(),
                                                                        uri -> {
                                                                                            if (uri != null && isAdded()) install(uri);
                                                                        }
                                            );

                                                private static final String[][] MODS = {
                                                            {"Montana Client", "montana-1.21.4.jar", "1.0.1.0"},
                                                                    {"Daamky DLC", "daamky-dlc-1.21.11.jar", "1.0.1.0"},
                                                                            {"MondayRecode", "MondayRecode-1.2-obf.jar", "1.1.0"},
                                                                                    {"Fabric API", "fabric-api-1.21.11.jar", "1.0.1.0"}
                                                };

                                                    @Override
                                                        public void onCreate(@Nullable Bundle state) {
                                                                    super.onCreate(state);
                                                                            executor = Executors.newSingleThreadExecutor();
                                                        }

                                                            @Nullable
                                                                @Override
                                                                    public View onCreateView(@NonNull LayoutInflater inflater,
                                                                                @Nullable ViewGroup parent, @Nullable Bundle state) {

                                                                                            LinearLayout root = new LinearLayout(requireContext());
                                                                                                    root.setOrientation(LinearLayout.VERTICAL);

                                                                                                            int p = (int) (16 * getResources()
                                                                                                                        .getDisplayMetrics().density);
                                                                                                                                root.setPadding(p, p, p, p);

                                                                                                                                        TextView title = new TextView(requireContext());
                                                                                                                                                title.setText("Визуалы и Читы");
                                                                                                                                                        title.setTextSize(20);
                                                                                                                                                                title.setGravity(Gravity.CENTER);
                                                                                                                                                                        root.addView(title);

                                                                                                                                                                                addButton(root, "+ Добавить свой .jar",
                                                                                                                                                                                            v -> picker.launch(new String[]{"*/*"}));

                                                                                                                                                                                                    for (String[] mod : MODS) {
                                                                                                                                                                                                                    addButton(root, mod[0],
                                                                                                                                                                                                                                    v -> download(mod, (LauncherMenuButton) v));
                                                                                                                                                                                                    }

                                                                                                                                                                                                            TextView label = new TextView(requireContext());
                                                                                                                                                                                                                    label.setText("Установленные моды:");
                                                                                                                                                                                                                            root.addView(label);

                                                                                                                                                                                                                                    list = new LinearLayout(requireContext());
                                                                                                                                                                                                                                            list.setOrientation(LinearLayout.VERTICAL);
                                                                                                                                                                                                                                                    root.addView(list);

                                                                                                                                                                                                                                                            ScrollView scroll = new ScrollView(requireContext());
                                                                                                                                                                                                                                                                    scroll.addView(root);

                                                                                                                                                                                                                                                                            refresh();
                                                                                                                                                                                                                                                                                    return scroll;
                                                                                }

                                                                                    private void addButton(LinearLayout parent, String text,
                                                                                                View.OnClickListener click) {
                                                                                                            LauncherMenuButton button =
                                                                                                                        new LauncherMenuButton(requireContext());
                                                                                                                                button.setText(text);
                                                                                                                                        button.setOnClickListener(click);
                                                                                                                                                parent.addView(button);
                                                                                                }

                                                                                                    private File directory() {
                                                                                                                Instance instance = Instances.loadSelectedInstance();
                                                                                                                        if (instance == null) return null;

                                                                                                                                File dir = new File(instance.getGameDirectory(), "mods");
                                                                                                                                        return dir.exists() || dir.mkdirs() ? dir : null;
                                                                                                    }

                                                                                                        private void refresh() {
                                                                                                                    if (list == null || !isAdded()) return;

                                                                                                                            list.removeAllViews();

                                                                                                                                    File dir = directory();
                                                                                                                                            File[] files = dir == null ? null :
                                                                                                                                                        dir.listFiles((d, n) ->
                                                                                                                                                                        n.toLowerCase(java.util.Locale.ROOT).endsWith(".jar"));

                                                                                                                                                                                if (files == null || files.length == 0) {
                                                                                                                                                                                                TextView empty = new TextView(requireContext());
                                                                                                                                                                                                            empty.setText("Папка mods пуста");
                                                                                                                                                                                                                        list.addView(empty);
                                                                                                                                                                                                                                    return;
                                                                                                                                                                                }

                                                                                                                                                                                        for (File file : files) {
                                                                                                                                                                                                        addButton(list, "Удалить: " + file.getName(), v -> {
                                                                                                                                                                                                                            if (file.delete()) {
                                                                                                                                                                                                                                                    refresh();
                                                                                                                                                                                                                                                                        toast("Удалено: " + file.getName());
                                                                                                                                                                                                                            } else {
                                                                                                                                                                                                                                                    toast("Ошибка удаления");
                                                                                                                                                                                                                            }
                                                                                                                                                                                                        });
                                                                                                                                                                                        }
                                                                                                        }

                                                                                                            private String fileName(Uri uri) {
                                                                                                                        try (Cursor cursor = requireContext()
                                                                                                                                        .getContentResolver()
                                                                                                                                                        .query(uri, null, null, null, null)) {

                                                                                                                                                                        if (cursor != null && cursor.moveToFirst()) {
                                                                                                                                                                                            int index = cursor.getColumnIndex(
                                                                                                                                                                                                                    OpenableColumns.DISPLAY_NAME);
                                                                                                                                                                                                                                    if (index >= 0) return cursor.getString(index);
                                                                                                                                                                        }
                                                                                                                                                        } catch (Exception ignored) {
                                                                                                                                                        }
                                                                                                                                                                return null;
                                                                                                            }

                                                                                                                private void install(Uri uri) {
                                                                                                                            String name = fileName(uri);

                                                                                                                                    if (name == null ||
                                                                                                                                                !name.matches("[a-zA-Z0-9._-]+\\.jar")) {
                                                                                                                                                                toast("Выбери корректный JAR");
                                                                                                                                                                            return;
                                                                                                                                                }

                                                                                                                                                        File dir = directory();
                                                                                                                                                                if (dir == null) {
                                                                                                                                                                                toast("Нет выбранного профиля");
                                                                                                                                                                                            return;
                                                                                                                                                                }

                                                                                                                                                                        android.content.ContentResolver resolver =
                                                                                                                                                                                    requireContext().getContentResolver();

                                                                                                                                                                                            executor.execute(() -> {
                                                                                                                                                                                                            File temp = new File(dir, name + ".tmp");
                                                                                                                                                                                                                        File target = new File(dir, name);

                                                                                                                                                                                                                                    try (InputStream in = resolver.openInputStream(uri);
                                                                                                                                                                                                                                                     FileOutputStream out = new FileOutputStream(temp)) {

                                                                                                                                                                                                                                                                        if (in == null)
                                                                                                                                                                                                                                                                                            throw new IOException("Файл недоступен");

                                                                                                                                                                                                                                                                                                            copy(in, out);
                                                                                                                                                                                                                                                                                                                            validateJar(temp);
                                                                                                                                                                                                                                                                                                                                            replaceFile(temp, target);

                                                                                                                                                                                                                                                                                                                                                            handler.post(() -> {
                                                                                                                                                                                                                                                                                                                                                                                    if (!isAdded()) return;
                                                                                                                                                                                                                                                                                                                                                                                                        toast("Установлено: " + name);
                                                                                                                                                                                                                                                                                                                                                                                                                            refresh();
                                                                                                                                                                                                                                                                                                                                                            });

                                                                                                                                                                                                                                                     } catch (Exception e) {
                                                                                                                                                                                                                                                                        temp.delete();
                                                                                                                                                                                                                                                                                        String error = e.getMessage();

                                                                                                                                                                                                                                                                                                        handler.post(() -> {
                                                                                                                                                                                                                                                                                                                                if (isAdded())
                                                                                                                                                                                                                                                                                                                                                        toast("Ошибка: " + error);
                                                                                                                                                                                                                                                                                                        });
                                                                                                                                                                                                                                                     }
                                                                                                                                                                                            });
                                                                                                                }

                                                                                                                    private void download(String[] mod, LauncherMenuButton button) {
                                                                                                                                File dir = directory();

                                                                                                                                        if (dir == null) {
                                                                                                                                                        toast("Нет выбранного профиля");
                                                                                                                                                                    return;
                                                                                                                                        }

                                                                                                                                                button.setEnabled(false);
                                                                                                                                                        button.setText("Скачивание...");

                                                                                                                                                                executor.execute(() -> {
                                                                                                                                                                                File temp = new File(dir, mod[1] + ".tmp");
                                                                                                                                                                                            File target = new File(dir, mod[1]);
                                                                                                                                                                                                        HttpURLConnection connection = null;

                                                                                                                                                                                                                    try {
                                                                                                                                                                                                                                        URL url = new URL(BASE + mod[2] + "/" + mod[1]);
                                                                                                                                                                                                                                                        connection = (HttpURLConnection) url.openConnection();
                                                                                                                                                                                                                                                                        connection.setConnectTimeout(15000);
                                                                                                                                                                                                                                                                                        connection.setReadTimeout(30000);
                                                                                                                                                                                                                                                                                                        connection.setInstanceFollowRedirects(true);

                                                                                                                                                                                                                                                                                                                        int response = connection.getResponseCode();
                                                                                                                                                                                                                                                                                                                                        if (response != HttpURLConnection.HTTP_OK)
                                                                                                                                                                                                                                                                                                                                                            throw new IOException("HTTP " + response);

                                                                                                                                                                                                                                                                                                                                                                            try (InputStream in = connection.getInputStream();
                                                                                                                                                                                                                                                                                                                                                                                                 FileOutputStream out = new FileOutputStream(temp)) {
                                                                                                                                                                                                                                                                                                                                                                                                                        copy(in, out);
                                                                                                                                                                                                                                                                                                                                                                                                 }

                                                                                                                                                                                                                                                                                                                                                                                                                 validateJar(temp);
                                                                                                                                                                                                                                                                                                                                                                                                                                 replaceFile(temp, target);

                                                                                                                                                                                                                                                                                                                                                                                                                                                 handler.post(() -> {
                                                                                                                                                                                                                                                                                                                                                                                                                                                                        if (!isAdded()) return;
                                                                                                                                                                                                                                                                                                                                                                                                                                                                                            button.setEnabled(true);
                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                button.setText(mod[0]);
                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                    toast("Установлено: " + mod[1]);
                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                        refresh();
                                                                                                                                                                                                                                                                                                                                                                                                                                                 });

                                                                                                                                                                                                                    } catch (Exception e) {
                                                                                                                                                                                                                                        temp.delete();
                                                                                                                                                                                                                                                        String error = e.getMessage();

                                                                                                                                                                                                                                                                        handler.post(() -> {
                                                                                                                                                                                                                                                                                                if (!isAdded()) return;
                                                                                                                                                                                                                                                                                                                    button.setEnabled(true);
                                                                                                                                                                                                                                                                                                                                        button.setText(mod[0]);
                                                                                                                                                                                                                                                                                                                                                            toast("Ошибка: " + error);
                                                                                                                                                                                                                                                                        });

                                                                                                                                                                                                                    } finally {
                                                                                                                                                                                                                                        if (connection != null)
                                                                                                                                                                                                                                                            connection.disconnect();
                                                                                                                                                                                                                    }
                                                                                                                                                                });
                                                                                                                    }

                                                                                                                        private void copy(InputStream in, OutputStream out)
                                                                                                                                    throws IOException {
                                                                                                                                                byte[] buffer = new byte[8192];
                                                                                                                                                        int count;

                                                                                                                                                                while ((count = in.read(buffer)) != -1) {
                                                                                                                                                                                out.write(buffer, 0, count);
                                                                                                                                                                }

                                                                                                                                                                        out.flush();
                                                                                                                                    }

                                                                                                                                        private void validateJar(File file) throws IOException {
                                                                                                                                                    try (JarFile jar = new JarFile(file)) {
                                                                                                                                                                    if (!jar.entries().hasMoreElements())
                                                                                                                                                                                    throw new IOException("Некорректный или пустой JAR");
                                                                                                                                                    }
                                                                                                                                        }

                                                                                                                                            private void replaceFile(File temp, File target)
                                                                                                                                                        throws IOException {
                                                                                                                                                                    File backup = new File(target.getParentFile(),
                                                                                                                                                                                target.getName() + ".bak");

                                                                                                                                                                                        if (backup.exists() && !backup.delete())
                                                                                                                                                                                                    throw new IOException("Не удалось удалить резервный файл");

                                                                                                                                                                                                            boolean hadOldFile = target.exists();

                                                                                                                                                                                                                    if (hadOldFile && !target.renameTo(backup))
                                                                                                                                                                                                                                throw new IOException("Не удалось сохранить старый файл");

                                                                                                                                                                                                                                        if (!temp.renameTo(target)) {
                                                                                                                                                                                                                                                        if (hadOldFile) backup.renameTo(target);
                                                                                                                                                                                                                                                                    throw new IOException("Не удалось сохранить новый файл");
                                                                                                                                                                                                                                        }

                                                                                                                                                                                                                                                if (backup.exists()) backup.delete();
                                                                                                                                                        }

                                                                                                                                                            private void toast(String message) {
                                                                                                                                                                        if (isAdded()) {
                                                                                                                                                                                        Toast.makeText(requireContext(), message,
                                                                                                                                                                                                        Toast.LENGTH_LONG).show();
                                                                                                                                                                        }
                                                                                                                                                            }

                                                                                                                                                                @Override
                                                                                                                                                                    public void onDestroyView() {
                                                                                                                                                                                list = null;
                                                                                                                                                                                        super.onDestroyView();
                                                                                                                                                                    }

                                                                                                                                                                        @Override
                                                                                                                                                                            public void onDestroy() {
                                                                                                                                                                                        if (executor != null) executor.shutdownNow();
                                                                                                                                                                                                handler.removeCallbacksAndMessages(null);
                                                                                                                                                                                                        super.onDestroy();
                                                                                                                                                                            }
}

                                                                                                                                                                                                                            }
                                                                                                                                                                                                        }
                                                                                                                                                                                                    }
                                                                        }
                                            )
}