package com.nexvary.smartcleaner;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Build;
import android.os.storage.StorageManager;
import android.os.storage.StorageVolume;
import java.util.ArrayList;
import java.util.List;

public final class StorageVolumePicker {
    private StorageVolumePicker() {}

    public static void choose(Activity activity, int requestCode) {
        StorageManager manager = (StorageManager) activity.getSystemService(Activity.STORAGE_SERVICE);
        List<StorageVolume> volumes = manager == null ? new ArrayList<>() : manager.getStorageVolumes();

        if (volumes.isEmpty()) {
            openGenericTree(activity, requestCode);
            return;
        }

        ArrayList<String> labels = new ArrayList<>();
        ArrayList<StorageVolume> usable = new ArrayList<>();
        for (StorageVolume volume : volumes) {
            if (volume == null) continue;
            String label;
            if (volume.isPrimary()) {
                label = activity.getString(R.string.phone_storage);
            } else {
                String description = volume.getDescription(activity);
                label = (description == null || description.trim().isEmpty())
                        ? activity.getString(R.string.sd_card)
                        : activity.getString(R.string.sd_card) + " • " + description;
            }
            usable.add(volume);
            labels.add(label);
        }

        labels.add(activity.getString(R.string.choose_other_folder));

        new AlertDialog.Builder(activity)
                .setTitle(R.string.choose_storage_location)
                .setItems(labels.toArray(new String[0]), (dialog, which) -> {
                    if (which >= usable.size()) {
                        openGenericTree(activity, requestCode);
                        return;
                    }
                    StorageVolume volume = usable.get(which);
                    Intent intent;
                    if (Build.VERSION.SDK_INT >= 29) {
                        intent = volume.createOpenDocumentTreeIntent();
                    } else {
                        intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
                    }
                    intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                            | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                            | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                    activity.startActivityForResult(intent, requestCode);
                })
                .show();
    }

    private static void openGenericTree(Activity activity, int requestCode) {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        activity.startActivityForResult(intent, requestCode);
    }
}
