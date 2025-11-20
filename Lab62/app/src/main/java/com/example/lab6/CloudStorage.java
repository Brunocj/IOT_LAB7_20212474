package com.example.lab6;

import android.net.Uri;

import com.google.android.gms.tasks.Task;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

public class CloudStorage {

    private final FirebaseStorage storage;

    public CloudStorage() {
        // 1) Conexión al servicio
        storage = FirebaseStorage.getInstance();
    }

    // 2) Guardar archivo (imagen)
    public Task<Uri> subirImagen(String uid, Uri fileUri) {
        StorageReference ref = storage.getReference()
                .child("perfil/" + uid + ".jpg");

        return ref.putFile(fileUri)
                .continueWithTask(task -> {
                    if (!task.isSuccessful()) {
                        throw task.getException();
                    }
                    // 3) Obtener URL pública
                    return ref.getDownloadUrl();
                });
    }
}