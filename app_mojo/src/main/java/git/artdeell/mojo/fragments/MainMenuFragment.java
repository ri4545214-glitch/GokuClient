package git.artdeell.mojo.fragments;

import static git.artdeell.mojo.Tools.openPath;
import static git.artdeell.mojo.Tools.shareLog;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.BitmapFactory;
import android.net.Uri;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.graphics.Typeface;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.kdt.mcgui.ProgressLayout;
import com.kdt.mcgui.mcVersionSpinner;

import git.artdeell.mojo.CustomControlsActivity;
import git.artdeell.mojo.R;

import git.artdeell.mojo.Tools;
import git.artdeell.mojo.contracts.OpenDocumentWithExtension;
import git.artdeell.mojo.extra.ExtraConstants;
import git.artdeell.mojo.extra.ExtraCore;
import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;
import git.artdeell.mojo.utils.FileUtils;

import java.io.File;

public class MainMenuFragment extends Fragment {
    public static final String TAG = "MainMenuFragment";

    private mcVersionSpinner mVersionSpinner;

    private final ActivityResultLauncher<String[]> mBackgroundPicker =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), uri -> {
                if (uri == null || getView() == null) return;
                try {
                    requireContext().getContentResolver().takePersistableUriPermission(
                            uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    requireContext().getSharedPreferences("goku_appearance", Context.MODE_PRIVATE)
                            .edit().putString("background_uri", uri.toString()).apply();
                    applyCustomBackground(getView(), uri);
                } catch (Exception e) {
                    Toast.makeText(requireContext(), "Could not use that image.", Toast.LENGTH_LONG).show();
                }
            });

    private final ActivityResultLauncher<Object> mModInstallerLauncher =
            registerForActivityResult(new OpenDocumentWithExtension("jar"), (data)->{
                if(data != null) Tools.launchModInstaller(requireContext(), data);
            });

    public MainMenuFragment(){
        super(R.layout.fragment_launcher);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Button mNewsButton = view.findViewById(R.id.news_button);
        Button mDiscordButton = view.findViewById(R.id.social_media_button);
        Button mCustomControlButton = view.findViewById(R.id.custom_control_button);
        Button mInstallJarButton = view.findViewById(R.id.install_jar_button);
        Button mShareLogsButton = view.findViewById(R.id.share_logs_button);
        Button mOpenDirectoryButton = view.findViewById(R.id.open_files_button);
        Button mCustomizeButton = view.findViewById(R.id.goku_customize_button);

        ImageButton mEditProfileButton = view.findViewById(R.id.edit_profile_button);
        Button mPlayButton = view.findViewById(R.id.play_button);
        mVersionSpinner = view.findViewById(R.id.mc_version_spinner);

        // Lightweight staggered entrance animation; avoids extra animation libraries.
        View[] menuItems = {mNewsButton, mDiscordButton, mCustomControlButton,
                mInstallJarButton, mShareLogsButton, mOpenDirectoryButton,
                mVersionSpinner, mEditProfileButton, mPlayButton};
        for (int i = 0; i < menuItems.length; i++) {
            View item = menuItems[i];
            item.setAlpha(0f);
            item.setTranslationY(14f);
            item.animate().alpha(1f).translationY(0f)
                    .setStartDelay(i * 45L).setDuration(260L).start();
        }
        // Pixel-like system monospace fallback; exact Minecraft font asset is not bundled yet.
        for (Button button : new Button[]{mNewsButton, mDiscordButton, mCustomControlButton,
                mInstallJarButton, mShareLogsButton, mOpenDirectoryButton, mPlayButton}) {
            button.setTypeface(Typeface.create("monospace", Typeface.BOLD));
        }

        mNewsButton.setOnClickListener(v -> Tools.openURL(requireActivity(), Tools.URL_HOME));
        mDiscordButton.setOnClickListener(v -> Tools.openURL(requireActivity(), getString(R.string.social_media_invite)));
        mCustomControlButton.setOnClickListener(v -> startActivity(new Intent(requireContext(), CustomControlsActivity.class)));
        mInstallJarButton.setOnClickListener(v -> runInstallerWithConfirmation());
        mEditProfileButton.setOnClickListener(v -> mVersionSpinner.openProfileEditor(requireActivity()));

        mPlayButton.setOnClickListener(v -> ExtraCore.setValue(ExtraConstants.LAUNCH_GAME, true));

        mShareLogsButton.setOnClickListener((v) -> shareLog(requireContext()));

        mOpenDirectoryButton.setOnClickListener((v)-> openGameDirectory(v.getContext()));
        mCustomizeButton.setOnClickListener(v -> showGokuCustomization(view));
        applySavedGokuBackground(view);


        mNewsButton.setOnLongClickListener((v)->{
            Tools.swapFragment(requireActivity(), GamepadMapperFragment.class, GamepadMapperFragment.TAG, null);
            return true;
        });
    }


    private void showGokuCustomization(View root) {
        String[] sections = {"Theme colors", "Background style", "Choose background image…", "Performance preset"};
        new AlertDialog.Builder(requireContext()).setTitle("Goku Customization")
                .setItems(sections, (dialog, which) -> {
                    if (which == 0) chooseGokuTheme(root);
                    else if (which == 1) chooseGokuBackground(root);
                    else if (which == 2) mBackgroundPicker.launch(new String[]{"image/*"});
                    else choosePerformancePreset();
                }).setNegativeButton("Close", null).show();
    }

    private void chooseGokuTheme(View root) {
        String[] names = {"Goku Blue", "Emerald", "Purple", "Classic"};
        int[][] colors = {
                {Color.rgb(16,24,39), Color.rgb(23,44,73)},
                {Color.rgb(10,35,30), Color.rgb(20,90,65)},
                {Color.rgb(28,18,45), Color.rgb(76,38,115)},
                {Color.rgb(30,30,30), Color.rgb(70,70,70)}
        };
        new AlertDialog.Builder(requireContext()).setTitle("Theme colors")
                .setSingleChoiceItems(names, -1, (d, which) -> {
                    requireContext().getSharedPreferences("goku_appearance", Context.MODE_PRIVATE)
                            .edit().putInt("theme", which).putInt("background", which).apply();
                    applyGokuColors(root, colors[which]);
                    d.dismiss();
                }).setNegativeButton("Cancel", null).show();
    }

    private void chooseGokuBackground(View root) {
        String[] names = {"Blue gradient", "Dark solid", "Green gradient", "Purple gradient"};
        int[][] colors = {
                {Color.rgb(16,24,39), Color.rgb(23,44,73)},
                {Color.rgb(12,12,16), Color.rgb(12,12,16)},
                {Color.rgb(8,32,24), Color.rgb(20,80,55)},
                {Color.rgb(25,15,40), Color.rgb(70,35,100)}
        };
        new AlertDialog.Builder(requireContext()).setTitle("Background style")
                .setSingleChoiceItems(names, -1, (d, which) -> {
                    requireContext().getSharedPreferences("goku_appearance", Context.MODE_PRIVATE)
                            .edit().putInt("background", which).apply();
                    applyGokuColors(root, colors[which]);
                    d.dismiss();
                }).setNegativeButton("Cancel", null).show();
    }

    private void choosePerformancePreset() {
        String[] presets = {"Low-end (reduced effects)", "Balanced", "High quality"};
        new AlertDialog.Builder(requireContext()).setTitle("Performance preset")
                .setSingleChoiceItems(presets, -1, (d, which) -> {
                    requireContext().getSharedPreferences("goku_performance", Context.MODE_PRIVATE)
                            .edit().putInt("preset", which).apply();
                    Toast.makeText(requireContext(),
                            "Preset saved; it does not change Minecraft graphics yet.",
                            Toast.LENGTH_LONG).show();
                    d.dismiss();
                }).setNegativeButton("Cancel", null).show();
    }

    private void applyCustomBackground(View root, Uri uri) throws Exception {
        try (java.io.InputStream stream = requireContext().getContentResolver().openInputStream(uri)) {
            android.graphics.Bitmap bitmap = BitmapFactory.decodeStream(stream);
            if (bitmap == null) throw new java.io.IOException("Unsupported image");
            root.setBackground(new BitmapDrawable(getResources(), bitmap));
        }
    }

    private void applySavedGokuBackground(View root) {
        String savedUri = requireContext().getSharedPreferences("goku_appearance", Context.MODE_PRIVATE)
                .getString("background_uri", null);
        if (savedUri != null) {
            try {
                applyCustomBackground(root, Uri.parse(savedUri));
                return;
            } catch (Exception ignored) { }
        }
        int[][] backgrounds = {
                {Color.rgb(16,24,39), Color.rgb(23,44,73)},
                {Color.rgb(12,12,16), Color.rgb(12,12,16)},
                {Color.rgb(8,32,24), Color.rgb(20,80,55)},
                {Color.rgb(25,15,40), Color.rgb(70,35,100)}
        };
        int selected = requireContext().getSharedPreferences("goku_appearance", Context.MODE_PRIVATE)
                .getInt("background", 0);
        applyGokuColors(root, backgrounds[Math.max(0, Math.min(selected, backgrounds.length - 1))]);
    }

    private void applyGokuColors(View root, int[] colors) {
        root.setBackground(new GradientDrawable(GradientDrawable.Orientation.TL_BR, colors));
    }

    private void openGameDirectory(Context context) {
        Instance instance = Instances.loadSelectedInstance();
        if(instance == null) {
            Toast.makeText(context, R.string.no_instance, Toast.LENGTH_LONG).show();
            return;
        }
        File gameDirectory = instance.getGameDirectory();
        if(FileUtils.ensureDirectorySilently(gameDirectory)) {
            openPath(context, gameDirectory, false);
        }else {
            Toast.makeText(context, R.string.gamedir_open_failed, Toast.LENGTH_LONG).show();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        ExtraCore.setValue(ExtraConstants.REFRESH_ACCOUNT_SPINNER, true);
    }

    private void runInstallerWithConfirmation() {
        if(!ProgressLayout.ensureNoOngoingTasks(requireContext())) return;
        mModInstallerLauncher.launch(null);
    }
}
