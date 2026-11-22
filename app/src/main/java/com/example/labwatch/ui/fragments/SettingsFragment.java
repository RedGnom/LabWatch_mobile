package com.example.labwatch.ui.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.example.labwatch.BuildConfig;
import com.example.labwatch.R;
import android.widget.TextView;

// Экран «Профиль»: информация о приложении и текущем адресе сервера
public class SettingsFragment extends Fragment {

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        TextView versionText = view.findViewById(R.id.settingsVersion);
        versionText.setText("Версия: " + BuildConfig.VERSION_NAME);

        TextView serverText = view.findViewById(R.id.settingsServerUrl);
        serverText.setText(BuildConfig.API_BASE_URL);
    }
}
