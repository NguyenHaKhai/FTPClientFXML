package com.ftpclient.fxml;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.ResourceBundle;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.text.Text;

public class ClientController implements Initializable, LogListener {

    @FXML
    private TreeView<ClientFile> clientFiles;

    @FXML
    private TextField commandLineInput;

    @FXML
    private Button connectButton;

    @FXML
    private Button createButton;

    @FXML
    private Text currentDir;

    @FXML
    private Button deleteButton;

    @FXML
    private Button downloadButton;

    @FXML
    private TextArea logMess;

    @FXML
    private TextField passwordEntered;

    @FXML
    private Button quitButton;

    @FXML
    private Button removeButton;

    @FXML
    private TreeView<ServerFile> serverFiles;

    @FXML
    private TextField serverIP;

    @FXML
    private TextField newDir;

    @FXML
    private TextField serverPort;

    @FXML
    private Button uploadButton;

    @FXML
    private TextField usernameEntered;

    private ControlConnection client;
    private String host;
    private int portNumber;
    private String username;
    private String password;
    private String dirToCreate;
    private Boolean successfulConAndLog = false; // indicate the user successfully connect and log in
    // here we should understand that dir is also a file(a special one)
    // so that we can use this to pass to delete and rmdir command
    private ClientFile pickedClientFile = null;
    private TreeItem<ServerFile> pickedServerFile = null;
    // handle client FS
    private File defaultRootFile;
    // here you can CHANGE THE DEFAULT PATH for testing and fitting in your computer
    // String defaultPath = System.getProperty("user.home") + File.separator + "Downloads";
    String defaultPath = "/Users/Me/Desktop/Khailambaitest/3rd_year/SS/CompNet2/project/clientRoot";

    @FXML
    void connectServer(ActionEvent event) {
        try {
            if (client != null && successfulConAndLog) {
                appendText("Already connected");
                return;
            }

            host = serverIP.getText().trim();

            portNumber = Integer.parseInt(serverPort.getText().trim());

            username = usernameEntered.getText().trim();

            password = passwordEntered.getText().trim();

            client = new ControlConnection(host, portNumber, this);
            client.connect();

            if (client.isConnected()) {
                appendText("Connected to " + host + ":" + portNumber);
                boolean logInAttempt = client.login(username, password);
                if(!logInAttempt) return;
                else successfulConAndLog = true;
            }

            serverFiles.setRoot(null);
            initializeServerFiles();

        } catch (IOException e) {
            appendText("Error with connect button: " + e.getMessage());
        }
    }

    @FXML
    void createDir(ActionEvent event) {
        try {
            if(client != null && successfulConAndLog){
                dirToCreate = newDir.getText();
                client.mkdir(dirToCreate);
            }
            else{
                appendText("Not connected");
            }
        } catch (IOException e) {
            appendText("Error with createButton");
        }
    }

    @FXML
    void deleteFile(ActionEvent event) {
        try {
            if(client != null && successfulConAndLog){
                if(pickedServerFile != null && !pickedServerFile.getValue().isDirectory()){
                    client.delete(getFullPath(pickedServerFile));
                }
                else if(pickedServerFile.getValue().isDirectory()) appendText("Please pick a file or use Remove to remove the chosen directory!");
                else appendText("Click on a file in the server FS to select the one to delete!");
            }
            else{
                appendText("Not connected");
            }
        } catch (IOException e) {
            appendText("Error with deleteButton");
        }
    }

    @FXML
    void disconnectServer(ActionEvent event) {
        try {
            if (client != null && successfulConAndLog) {
            client.disconnect();
            appendText("Disconnected from server");
            serverFiles.setRoot(null);
            currentDir.setText("/");
            successfulConAndLog = false;
            // pickedClientFile = null;
            pickedServerFile = null;
        } else {
            appendText("Not connected");
        }
        } catch (IOException e) {
            appendText("Error with disconnecButton: " + e.getMessage());
        }
    }

    @FXML
    void downFile(ActionEvent event) {
        try {
            if(client != null && successfulConAndLog){
                if(pickedServerFile != null){
                    implementGet(getFullPath(pickedServerFile));
                }
                else appendText("Click on a file in the server FS to select the one to download!");
            }
            else{
                appendText("Not connected");
            }
        } catch (IOException e) {
            appendText("Error with downloadButton");
        }
    }

    @FXML
    void removeDir(ActionEvent event) {
        try {
            if(client != null && successfulConAndLog){
                if(pickedServerFile != null && pickedServerFile.getValue().isDirectory()){
                    client.rmdir(getFullPath(pickedServerFile));
                }
                else if(!pickedServerFile.getValue().isDirectory()) appendText("Please pick a dir or use Delete to delete the chosen file!");
                else appendText("Click on a dir in the server FS to select the one to remove!");
            }
            else{
                appendText("Not connected");
            }
        } catch (IOException e) {
            appendText("Error with removeButton");
        }
    }

    @FXML
    void saveIP(ActionEvent event) {
        host = serverIP.getText().trim();
        if (host.isEmpty()) {
            host = "127.0.0.1";
            serverIP.setText(host);
        }
        appendText("Saved server IP: " + host);
    }

    @FXML
    void savePass(ActionEvent event) {
        password = passwordEntered.getText().trim();
    }

    @FXML
    void savePort(ActionEvent event) {
        String value = serverPort.getText().trim();
        try {
            portNumber = Integer.parseInt(value);
            appendText("Saved server port: " + portNumber);
        } catch (NumberFormatException e) {
            appendText("Invalid port: " + value + ", using " + 21);
            portNumber = 21;
            serverPort.setText(String.valueOf(portNumber));
        }
    }

    @FXML
    void saveUser(ActionEvent event) {
        username = usernameEntered.getText().trim();
        if (username.isEmpty()) {
            username = "anonymous";
            usernameEntered.setText(username);
        }
        appendText("Saved username: " + username);
    }

    @FXML
    void saveNewDir(ActionEvent event) {
        dirToCreate = newDir.getText();
        if (dirToCreate.isEmpty()) {
            dirToCreate = "dir";
            newDir.setText(dirToCreate);
        }
        appendText("Saved username: " + dirToCreate);
    }

    @FXML
    void uploadFile(ActionEvent event) {
        try {
            if(client != null && successfulConAndLog){
                if(pickedClientFile != null){
                    String absolutePath = pickedClientFile.getFile().getPath();
                    // EDGE case: root is selected
                    if(absolutePath.equals(defaultPath)){
                        appendText("Select other files. You likely picked the root");
                    }
                    // for example clientRoot/hi/te.txt -> parsedPath: hi/te.txt
                    String parsedPath = absolutePath.substring(defaultPath.length() + 1);
                    appendText(parsedPath);

                    implementPut(parsedPath);
                }
                else appendText("Click on a file in the client FS to select the one to upload!");
            }
            else{
                appendText("Not connected");
            }
        } catch (IOException e) {
            appendText("Error with uploadButton");
        }
    }

    @FXML
    void userUseCLI(ActionEvent event) throws IOException {
        try {
            if (client == null || !successfulConAndLog) {
                appendText("Not connected. Please connect first.");
                commandLineInput.clear();
                return;
            }

            String input = commandLineInput.getText().trim(); // this means we dont allow white space at the end of files and folders

            if(input.equals("bye")) {
                client.disconnect();
                appendText("Disconnected from server");
                serverFiles.setRoot(null);
                currentDir.setText("/");
            }
            else if(input.equals("pwd")) {
                FTPresponse rep = client.pwd();
                appendText(rep.getMessage());
            }
            else if(input.length() >= 3 && input.substring(0,2).equals("ls")) {
                if(input.charAt(2) == ' ') client.ls(input.substring(3));
                else appendText("Invalid command!");
            }
            else if(input.equals("ls")) {
                client.ls("");
            }
            else if(input.length() >= 5 && input.substring(0,4).equals("nlst")) {
                if(input.charAt(4) == ' ') client.nlst(input.substring(5));
                else appendText("Invalid command!");
            }
            else if(input.equals("nlst")) {
                client.nlst("");
            }
            else if(input.length() >= 5 && input.substring(0,4).equals("mlsd")) {
                if(input.charAt(4) == ' ') client.mlsd(input.substring(5));
                else appendText("Invalid command!");
            }
            else if(input.equals("mlsd")) {
                client.mlsd("");
            }
            else if(input.length() >= 4 && input.substring(0,3).equals("cwd")) {
                if(input.charAt(3) == ' ') {
                    FTPresponse rep = client.cwd(input.substring(4));
                    appendText(rep.getMessage());
                    
                    String extractedDir = getCurrentDir();
                    currentDir.setText(extractedDir);
                }
                else appendText("Invalid command!");
            }
            else if(input.length() >= 4 && input.substring(0,3).equals("get")) {
                if(input.charAt(3) == ' '){
                    String fileName = input.substring(4);
                    // byte[] fileBytes = client.get(fileName);
                    // // dir checking is handled at ControlConnection.java
                    // if(fileBytes == null) {
                    //     appendText("File does not exist!");
                    //     commandLineInput.clear();
                    //     return;
                    // }
                    // String newName = fileName;
                    // File file = new File(defaultRootFile, newName);
                    // // deals if the file name is already existed
                    // int counter = 2;
                    // while(file.exists()) {
                    //     newName = counter + "-" + fileName;
                    //     file = new File(defaultRootFile, newName);
                    //     counter++;
                    // }
                    
                    // try (FileOutputStream fos = new FileOutputStream(file)) {
                    //     fos.write(fileBytes);
                    // }
                    
                    // // Show user the current dir
                    // // String userDir = System.getProperty("user.dir");
                    // appendText("File is successfully mounted at: " + defaultPath);
                    implementGet(fileName);
                }
                else appendText("Invalid command!");   
            }
            else if(input.length() >= 4 && input.substring(0,3).equals("put")) {
                if(input.charAt(3) == ' '){
                    String fileName = input.substring(4);
                    // File file = new File(defaultRootFile, fileName);
                    // if(file.exists()) {
                    //     // still need to handle if this is a dir name, not a file name
                    //     if(file.isDirectory()){
                    //         appendText("'" + fileName + "' is a directory. Please choose a file to upload.");
                    //         commandLineInput.clear();
                    //         return;
                    //     }

                    //     byte[] fileContents;
                    //     try (FileInputStream fis = new FileInputStream(file)) {
                    //         ByteArrayOutputStream byteArr = new ByteArrayOutputStream();
                    //         int dataBytes = fis.read();
                    //         while(dataBytes != -1) {
                    //             byteArr.write(dataBytes);
                    //             dataBytes = fis.read();
                    //         }       
                    //         fileContents = byteArr.toByteArray();
                    //     }
                        
                    //     client.put(fileName, fileContents);
                    // }
                    // else {
                    //     appendText("File not existed. Try another file!");
                    //     // continue;
                    // }
                    implementPut(fileName);
                }
                else appendText("Invalid command!");
            }
            else if(input.length() >= 6 && input.substring(0,5).equals("mkdir")) {
                if(input.charAt(5) == ' ') client.mkdir(input.substring(6));
                else appendText("Invalid command!");
            }
            else if(input.length() >= 6 && input.substring(0,5).equals("rmdir")) {
                if(input.charAt(5) == ' ') client.rmdir(input.substring(6));
                else appendText("Invalid command!");
            }
            else if(input.length() >= 7 && input.substring(0,6).equals("delete")) {
                if(input.charAt(6) == ' ') client.delete(input.substring(7));
                else appendText("Invalid command!");
            }
            else {
                appendText("Not detect any potential commands!");
                appendText("Invalid command!");
            }
            commandLineInput.clear();
            
        } catch (IOException e) {
            commandLineInput.clear();
            appendText("Error with CLI: " + e.getMessage());
        }
    }

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        // throw new UnsupportedOperationException("Unimplemented method 'initialize'");
        appendText("Controller initialized");

        // here we only initial user file system, since we only get the server file system
        // when connected
        defaultRootFile = new File(defaultPath);
        ClientFile defaultRootFileItem = new ClientFile(defaultRootFile);

        TreeItem<ClientFile> clientRoot = new TreeItem<>(defaultRootFileItem);

        // File[] subfiles = defaultRootFileItem.getFile().listFiles();    
        // // added check for empty array otw it will disappear the triangle!
        // if(subfiles != null && subfiles.length != 0){
        //     for(File x : subfiles){
        //         ClientFile aClientFile = new ClientFile(x);
        //         TreeItem<ClientFile> childNode = new TreeItem<>(aClientFile);
        //         clientRoot.getChildren().add(childNode);
        //         if(aClientFile.getFile().isDirectory()){
        //             childNode.getChildren().add(null);
        //             lazyLoadingClient(childNode); // recursively call the method for the child node also
        //         }
        //     }
        // }

        clientRoot.getChildren().add(null);
        lazyLoadingClient(clientRoot);

        clientFiles.setRoot(clientRoot);
        
        // next: we implement saved user chosen file for the middle buttons to work
        // since exceptions with folders(dir, file) are handled in CLI and ControlConnection
        // we dont deal with them here
        clientFiles.getSelectionModel().selectedItemProperty().addListener((observed, oldVal, newVal) -> {
            if (newVal != null) {
                pickedClientFile = newVal.getValue();
                appendText("Selected Client File saved: " + newVal.getValue());
            }
        });

        // Move on to the server files
        // only create it when connected

        // do the same just like clientFiles
        serverFiles.getSelectionModel().selectedItemProperty().addListener((observed, oldVal, newVal) -> {
            if (newVal != null) {
                pickedServerFile = newVal;
                appendText("Selected Server File saved: " + newVal.getValue());
            }
        });
    }

    private void initializeServerFiles() throws IOException{
        ServerFile rootServerFile = new ServerFile();
        TreeItem<ServerFile> root = new TreeItem<>(rootServerFile);

        root.getChildren().add(null);
        lazyLoadingServer(root);

        serverFiles.setRoot(root);
    }

    private void lazyLoadingClient(TreeItem<ClientFile> root){
        // implement lazy loading for client
        root.addEventHandler(TreeItem.branchExpandedEvent(), (TreeItem.TreeModificationEvent<ClientFile> event) -> {
            // TreeItem<ClientFile> source = (TreeItem<ClientFile>) ((TreeItem.TreeModificationEvent<?>) event).getTreeItem(); 
            TreeItem<ClientFile> source = event.getTreeItem();
            // avoid appendText executed multiple times for empty dirs(due to bubble up)
            // if (event.getTreeItem() != root) {
            //     return; 
            // }

            if(source.getChildren().contains(null)){
                ClientFile triggeredFileItem = source.getValue();
                appendText("Fetching children from client for: " + triggeredFileItem + ". Collapse and Open again to see updated changes");
                File[] subfiles = triggeredFileItem.getFile().listFiles();
                
                // added check for empty array otw it will disappear the triangle!
                if(subfiles != null && subfiles.length != 0){
                    // clear the dir first to remove the dumm node (null)
                    source.getChildren().clear();
                    for(File x : subfiles){
                        ClientFile aClientFile = new ClientFile(x);
                        TreeItem<ClientFile> childNode = new TreeItem<>(aClientFile);
                        source.getChildren().add(childNode);
                        if(aClientFile.getFile().isDirectory()){
                            childNode.getChildren().add(null);
                            //lazyLoadingClient(childNode); // recursively call the method for the child node also
                        }
                    }
                }
            }
        });

        // Now we try to deal with updates from external sources
        root.addEventHandler(TreeItem.branchCollapsedEvent(), (TreeItem.TreeModificationEvent<ClientFile> event) -> {
            // TreeItem<ClientFile> source = (TreeItem<ClientFile>) ((TreeItem.TreeModificationEvent<?>) event).getTreeItem(); 
            TreeItem<ClientFile> source = event.getTreeItem();
            // simply clear its children and add dumm children to it again :)?
            source.getChildren().clear();
            source.getChildren().add(null);
        });
    }

    // Call after connecting(click the connect button)
    private void lazyLoadingServer(TreeItem<ServerFile> root) {
        // implement lazy loading for server
        // Handle expansion events
        root.addEventHandler(TreeItem.branchExpandedEvent(), (TreeItem.TreeModificationEvent<ServerFile> event)  -> {
            // TreeItem<ServerFile> source = (TreeItem<ServerFile>) ((TreeItem.TreeModificationEvent<?>) event).getTreeItem(); 
            TreeItem<ServerFile> source = event.getTreeItem();

            // // avoid appendText executed multiple times for empty dirs(due to bubble up)
            // if (event.getTreeItem() != root) {
            //     return; 
            // }

            if(source.getChildren().contains(null)) {
                ServerFile triggeredFileItem = source.getValue();
                appendText("Fetching children from server for: " + triggeredFileItem + ". Collapse and Open again to see updated changes");
                
                try {
                    // Fetch the new list from the server: make sure pass the full path to mlsd command
                    ArrayList<String> subFiles = client.mlsd(getFullPath(source));
                    
                    if (subFiles != null && !subFiles.isEmpty()) {
                        // Clear the dummy node
                        source.getChildren().clear();
                        for (String fileInfo : subFiles) {
                            ServerFile aServerFile = new ServerFile(fileInfo);
                            TreeItem<ServerFile> childNode = new TreeItem<>(aServerFile);
                            
                            source.getChildren().add(childNode);
                            
                            // continue to add null to subdirs
                            if (aServerFile.isDirectory()) {
                                childNode.getChildren().add(null);
                                // lazyLoadingServer(childNode);
                            }
                        }
                    }
                } catch (IOException e) {
                    appendText("Failed to fetch directory contents: " + e.getMessage());
                }
            }
        });

        // handle collapse events
        root.addEventHandler(TreeItem.branchCollapsedEvent(), (TreeItem.TreeModificationEvent<ServerFile> event)  -> {
            // check for this line
            // TreeItem<ServerFile> source = (TreeItem<ServerFile>) ((TreeItem.TreeModificationEvent<?>) event).getTreeItem(); 
            TreeItem<ServerFile> source = event.getTreeItem();
            // Clear children and add dummy node back
            source.getChildren().clear();
            source.getChildren().add(null);
        });
    }

    private String getCurrentDir() throws IOException{
            // 257<space>"<directory-name>"<space><commentary>
            // so we try to parse the directory-name
            // ": index 0
            // find the closing "
            FTPresponse textContainsDirRep = client.pwd();
            String textContainsDir = textContainsDirRep.getMessage();
            int openQuote = 0;
            int closeQuote = 1;
            while(textContainsDir.charAt(closeQuote) != '"') closeQuote++;
            return textContainsDir.substring(openQuote, closeQuote + 1);
    }

    private String getFullPath(TreeItem<ServerFile> item) {
        String result = "";
        TreeItem<ServerFile> current = item;
        while (current != null) {
            String parentDir = current.getValue().getName() + "/";
            result = parentDir + result;
            // Move one level up
            current = current.getParent();
        }
        return result.substring(0, result.length() - 1); // discard the trailing "/"
    }

    // NOTE: fileName can be represented by the PATHNAME: not only its name
    // RULE: trailing "/" is tolerant for some servers, but here I explicitly avoid it
    private void implementGet(String fileName) throws IOException{
        if(fileName.endsWith("/")){
            appendText("No trailing / please!");
            return;
        }
        
        byte[] fileBytes = client.get(fileName);
        // dir checking is handled at ControlConnection.java
        if(fileBytes == null) {
            appendText("File does not exist! or a Directory is chosen!");
            commandLineInput.clear();
            return;
        }
        
        // handle if it is a pathname
        // in case a filename only: lastIdx returns -1 -> works normally
        int lastIdx = fileName.lastIndexOf("/");
        String newName = fileName.substring(lastIdx + 1);

        File file = new File(defaultRootFile, newName);
        // appendText("go behind file!");
        appendText(file.toString());

        // deals if the file name is already existed
        int counter = 2;
        String coreName = newName;
        while(file.exists()) {
            newName = counter + "-" + coreName;
            file = new File(defaultRootFile, newName);
            counter++;
        }
        
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(fileBytes);
        }
        
        // Show user the current dir
        // String userDir = System.getProperty("user.dir");
        appendText("File is successfully mounted at: " + defaultPath);
    }

    // NOTE: fileName is represented by the PATHNAME: not only its name
    private void implementPut(String fileName) throws IOException{

        // RULE: trailing "/" is tolerant for some servers, but here I explicitly avoid it
        if(fileName.endsWith("/")){
            appendText("No trailing / please!");
            return;
        }

        boolean absolutePath = fileName.startsWith(defaultPath);
        if(absolutePath){
            appendText("Asolute path is not allowed. Usage: put [root's child]/.../...");
            return;
        }

        File file = new File(defaultRootFile, fileName);
        if(file.exists()) {
            // still need to handle if this is a dir name, not a file name
            if(file.isDirectory()){
                appendText("'" + fileName + "' is a directory. Please choose a file to upload.");
                commandLineInput.clear();
                return;
            }

            byte[] fileContents;
            try (FileInputStream fis = new FileInputStream(file)) {
                ByteArrayOutputStream byteArr = new ByteArrayOutputStream();
                int dataBytes = fis.read();
                while(dataBytes != -1) {
                    byteArr.write(dataBytes);
                    dataBytes = fis.read();
                }       
                fileContents = byteArr.toByteArray();
            }
            
            // extract the last name only
            client.put(file.getName(), fileContents);
        }
        else {
            appendText("File not existed. Try another file!");
            // continue;
        }
    }

    private void appendText(String text) {
        Platform.runLater(() -> logMess.appendText(text + "\n"));
    }

    @Override
    public void onLog(String message) {
        appendText(message);
    }

}

