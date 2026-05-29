package com.ftpclient.fxml;

import java.io.File;

/**
 * Class represents a file on the client file system.
 */
public class ClientFile {
    private File file;

    public ClientFile(File file) {
        this.file = file;
    }

    public File getFile() {
        return file;
    }

    @Override
    public String toString() {
        String name = file.getName();
        if (name.isEmpty()) {
            return file.getPath(); // deal with root drives like "/"
        }
        return name;
    }
}
