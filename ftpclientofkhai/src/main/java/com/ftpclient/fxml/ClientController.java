package com.ftpclient.fxml;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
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
    private TextField uploadFileName;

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

    private String fileNametoUpload;

    private Boolean successfulConAndLog = false; // indicate the user successfully connect and log in

    // here we should understand that dir is also a file(a special one)
    // so that we can use this to pass to delete and rmdir command
    private ClientFile pickedClientFile = null;
    private TreeItem<ServerFile> pickedServerFile = null;
    
    // handle client FS
    private File defaultRootFile;

    // here you can CHANGE THE DEFAULT PATH for testing and fitting in your computer
    // String defaultPath = System.getProperty("user.home") + File.separator + "Downloads";
    // String defaultPath = System.getProperty("user.home") + File.separator + "Desktop";
    String defaultPath = System.getProperty("user.home"); // change as you need(examples above)

    // for refresh method
    private Map<String, TreeItem<ServerFile>> serverDirNodeMap = new HashMap<>();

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
            initializeServerFiles("/");

        } catch (IOException e) {
            appendText("Error with connect button: " + e.getMessage());
        }
    }

    @FXML
    void createDir(ActionEvent event) {
        try {
            if(client != null && successfulConAndLog){
                dirToCreate = newDir.getText();
                boolean createSuccessful = client.mkdir(dirToCreate);
                if(createSuccessful){
                    updateChangedDirServer(dirToCreate);
                }
            }
            else{
                appendText("Not connected");
            }
        } catch (IOException e) {
            appendText("Error with createButton " + e.getMessage());
        }
    }

    @FXML
    void deleteFile(ActionEvent event) {
        try {
            if(client != null && successfulConAndLog){
                if(pickedServerFile != null && !pickedServerFile.getValue().isDirectory()){
                    String fileName = getFullPath(pickedServerFile);
                    boolean deleteSuccessful = client.delete(fileName);

                    if(deleteSuccessful) {
                        updateChangedDirServer(fileName);
                    }
                }
                else if(pickedServerFile != null && pickedServerFile.getValue().isDirectory()) appendText("Please pick a file or use Remove to remove the chosen directory!");
                else appendText("Click on a file in the server FS to select the one to delete!");
            }
            else{
                appendText("Not connected");
            }
        } catch (IOException e) {
            appendText("Error with deleteButton: " + e.getMessage());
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
            appendText("Error with downloadButton: " + e.getMessage());
        }
    }

    @FXML
    void removeDir(ActionEvent event) {
        try {
            if(client != null && successfulConAndLog){
                if(pickedServerFile != null && pickedServerFile.getValue().isDirectory()){
                    String fileName = getFullPath(pickedServerFile);
                    boolean removeSuccessful = client.rmdir(fileName);

                    if(removeSuccessful) {
                        serverDirNodeMap.remove(fileName); // fileName is a relative path
                        updateChangedDirServer(fileName); 
                    }               
                }
                else if(pickedServerFile != null && !pickedServerFile.getValue().isDirectory()) appendText("Please pick a dir or use Delete to delete the chosen file!");
                else appendText("Click on a dir in the server FS to select the one to remove!");
            }
            else{
                appendText("Not connected");
            }
        } catch (IOException e) {
            appendText("Error with removeButton: " + e.getMessage());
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
        appendText("Saved dir name: " + dirToCreate);
    }

    @FXML
    void saveNewFileNametoUpload(ActionEvent event) {
        fileNametoUpload = uploadFileName.getText();
        if (fileNametoUpload.isEmpty()) {
            fileNametoUpload = "fileNametoUpload.txt";
            uploadFileName.setText(fileNametoUpload);
            appendText("File name must not be empty. Set to fileNametoUpload.txt by default!");
            return;
        }
        appendText("Saved file name to upload: " + fileNametoUpload);
    }

    @FXML
    void uploadFile(ActionEvent event) {
        try {
            if(client != null && successfulConAndLog){
                if(pickedClientFile != null){
                    fileNametoUpload = uploadFileName.getText();
                    String absolutePathToUploadFile = currentDir.getText() + "/" + fileNametoUpload;

                    implementPut(absolutePathToUploadFile);
                }
                else appendText("Click on a file in the client FS to select the one to upload!");
            }
            else{
                appendText("Not connected");
            }
        } catch (IOException e) {
            appendText("Error with uploadButton: " + e.getMessage());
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

            if(input.equals("pwd")) {
                String rep = client.pwd();
                appendText(rep);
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
                    String rep = client.cwd(input.substring(4));
                    appendText(rep);
                    
                    // update current directory display and server file tree
                    String extractedDir = getCurrentDir();
                    if(!extractedDir.equals(currentDir.getText())){
                        currentDir.setText(extractedDir);
                        // update server files tree to show the new current directory
                        try {
                            updateServerFiles();
                        } catch (IOException e) {
                            appendText("Error updating server files after CWD change the directory: " + e.getMessage());
                        }
                    }
                }
                else appendText("Invalid command!");
            }
            else if(input.length() >= 4 && input.substring(0,3).equals("get")) {
                if(input.charAt(3) == ' '){
                    String fileName = input.substring(4);
                    implementGet(fileName);
                }
                else appendText("Invalid command!");   
            }
            else if(input.length() >= 4 && input.substring(0,3).equals("put")) {
                if(input.charAt(3) == ' '){
                    String fileName = input.substring(4);
                    implementPut(fileName);
                }
                else appendText("Invalid command!");
            }
            else if(input.length() >= 6 && input.substring(0,5).equals("mkdir")) {
                if(input.charAt(5) == ' '){
                    // RULE: trailing "/" is tolerant for some servers, but here I explicitly avoid it
                    String fileName = input.substring(6);
                    if(fileName.endsWith("/")){
                        appendText("No trailing / please!");
                        return;
                    }
                    boolean createSuccessful = client.mkdir(fileName);
                    if(createSuccessful){
                        updateChangedDirServer(fileName);
                    }
                }
                else appendText("Invalid command!");
            }
            else if(input.length() >= 6 && input.substring(0,5).equals("rmdir")) {
                if(input.charAt(5) == ' ') {
                    // RULE: trailing "/" is tolerant for some servers, but here I explicitly avoid it
                    String fileName = input.substring(6);
                    if(fileName.endsWith("/")){
                        appendText("No trailing / please!");
                        return;
                    }
                    boolean removeSuccessful = client.rmdir(fileName);
                    if(removeSuccessful){
                        String relativeFileName; // also the key
                        if(fileName.contains("/")){
                            relativeFileName = normalizeToRelativePath(fileName);
                        }
                        else relativeFileName = "";
                        serverDirNodeMap.remove(relativeFileName);
                        updateChangedDirServer(fileName);
                    }
                }
                else appendText("Invalid command!");
            }
            else if(input.length() >= 7 && input.substring(0,6).equals("delete")) {
                if(input.charAt(6) == ' ') {
                    // RULE: trailing "/" is tolerant for some servers, but here I explicitly avoid it
                    String fileName = input.substring(7);
                    if(fileName.endsWith("/")){
                        appendText("No trailing / please!");
                        return;
                    }
                    boolean deleteSuccessful = client.delete(fileName);
                    if(deleteSuccessful){
                        updateChangedDirServer(fileName);
                    }
                }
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
        appendText("Controller initialized");

        // here we only initial user file system, since we only get the server file system
        // when connected
        defaultRootFile = new File(defaultPath);
        ClientFile defaultRootFileItem = new ClientFile(defaultRootFile);

        TreeItem<ClientFile> clientRoot = new TreeItem<>(defaultRootFileItem);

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
                uploadFileName.setText(pickedClientFile.toString());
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

    /**
     * Method used to initialize the server file system when the user connects
     * @param rootFromMLSDLine the string root parsed from the MLSD command
     * @throws IOException failed to initialize the server tree
     */
    private void initializeServerFiles(String rootFromMLSDLine) throws IOException{
        // here we have 2 options: to pass "/" as a root or to pass a MLSD line
        ServerFile rootServerFile;
        if(rootFromMLSDLine.equals("/")){
             rootServerFile = new ServerFile();
        }
        else rootServerFile = new ServerFile(rootFromMLSDLine);

        TreeItem<ServerFile> root = new TreeItem<>(rootServerFile);

        root.getChildren().add(null);
        lazyLoadingServer(root);

        serverFiles.setRoot(null);
        serverFiles.setRoot(root);
        serverDirNodeMap.put(getFullPath(root), root);
    }

    /**
     * Method used to update the server file tree after a CWD command changes the current directory
     * @throws IOException failed to update the tree when using CWD command
     */
    private void updateServerFiles() throws IOException {        
        String currentDirPath = currentDir.getText();
        
        // if at root, initialize with root
        if (currentDirPath.equals("/")) {
            initializeServerFiles("/");
            return;
        }
        
        // extract parent directory and current directory name
        int lastSlashIdx = currentDirPath.lastIndexOf("/");
        String parentPath = currentDirPath.substring(0, lastSlashIdx);
        if (parentPath.isEmpty()) {
            parentPath = "/";
        }
        String currentDirName = currentDirPath.substring(lastSlashIdx + 1);
        
        // get list of parent directory
        ArrayList<String> parentList = client.mlsd(parentPath);
        
        if (parentList != null && !parentList.isEmpty()) {
            // find the MLSD entry matching current directory
            for (String entry : parentList) {
                ServerFile tempFile = new ServerFile(entry);
                if (tempFile.getName().equals(currentDirName)) {
                    // found the directory -> initialize server files with this entry as root
                    serverDirNodeMap.clear(); // clear the hashmap before initializing new tree
                    initializeServerFiles(entry);
                    appendText("Server tree updated to: " + currentDirPath);
                    pickedServerFile = null;
                    return;
                }
            }
        }
    }

    /**
     *  Method used to update the server tree after successful operation of put, rmdir, mkdir, delete
     * @param fileName the file name that caused the change to the tree
     */
    private void updateChangedDirServer(String fileName){
        // clear up the heading / if there are more than 2
        fileName = fileName.replaceAll("/{2,}", "/");
        // two scenarios: user input a filename only and a dir

        // filename only -> cannot resolve to a File, since it will attach the local path to it -> have to look for "/" first
        Boolean pathName = fileName.contains("/");
        TreeItem<ServerFile> changedNode;
        if(!pathName){
            // filename only
            changedNode = serverFiles.getRoot();
        }
        else {
            // the pathname is provided
            int lastSlashIdx = fileName.lastIndexOf("/");
            String parentPath;
            if(lastSlashIdx == 0){
                parentPath = "/"; // edge case: root
            }
            else parentPath = fileName.substring(0, lastSlashIdx);

            // resolve to relative path
            String relativeParentPath = normalizeToRelativePath(parentPath);
            changedNode = serverDirNodeMap.get(relativeParentPath);
        }

        // refresh
        // check if the changed dir is expanded -> only need to handle this if it's expanded
        if(changedNode != null && changedNode.isExpanded()){
            appendText("Update in: " + changedNode.getValue());
            try {
                // fetch the new list from the server: make sure pass the full path to mlsd command
                ArrayList<String> subFiles = client.mlsd(getFullPath(changedNode));
                
                if (subFiles != null && !subFiles.isEmpty()) {
                    // clear the dummy node
                    changedNode.getChildren().clear();
                    for (String fileInfo : subFiles) {
                        ServerFile aServerFile = new ServerFile(fileInfo);
                        TreeItem<ServerFile> childNode = new TreeItem<>(aServerFile);
                        
                        changedNode.getChildren().add(childNode);
                        
                        // continue to add null to subdirs
                        if (aServerFile.isDirectory()) {
                            childNode.getChildren().add(null);
                            serverDirNodeMap.put(getFullPath(childNode), childNode); // this line is intended for create(mkdir)
                        }
                    }
                }
                else if(subFiles != null && subFiles.isEmpty()) {
                    changedNode.getChildren().clear();
                    changedNode.getChildren().add(null);
                }
            } catch (IOException e) {
                appendText("Error with updateChangedDir: " + e.getMessage());
            }
        }
        else if(changedNode == null) appendText("Null received in updateChangedDirServer()");
    }

    /**
     * Method used to convert absolute path to relative path
     * @param pathname the path to normalize
     * @return the relative path name
     */
    private String normalizeToRelativePath(String pathname){
        // edge case: pathname is "/"
        if(pathname.equals("/")) return "";
        // check if the path is relative or absolute
        String currentDirectory = currentDir.getText();
        boolean isAbsolutePath = pathname.startsWith(currentDirectory);
        if(isAbsolutePath){
            String relative = pathname.substring(currentDirectory.length());
            if(relative.startsWith("/")) {
                relative = relative.substring(1);
            }
            return relative;
        }
        else return pathname;
    }

    /**
     * Method used to build client file system. This is implemented by adding a null child to folders, and listing all subdirs and subfiles when expanded.
     * Also once the user closes the folder, it clears the list and adds the null child again
     * @param root the client root
     */
    private void lazyLoadingClient(TreeItem<ClientFile> root){
        // implement lazy loading for client
        root.addEventHandler(TreeItem.branchExpandedEvent(), (TreeItem.TreeModificationEvent<ClientFile> event) -> {
            // TreeItem<ClientFile> source = (TreeItem<ClientFile>) ((TreeItem.TreeModificationEvent<?>) event).getTreeItem(); 
            TreeItem<ClientFile> source = event.getTreeItem();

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

        // now we try to deal with updates from external sources
        root.addEventHandler(TreeItem.branchCollapsedEvent(), (TreeItem.TreeModificationEvent<ClientFile> event) -> {
            // TreeItem<ClientFile> source = (TreeItem<ClientFile>) ((TreeItem.TreeModificationEvent<?>) event).getTreeItem(); 
            TreeItem<ClientFile> source = event.getTreeItem();
            // simply clear its children and add dumm children to it again
            source.getChildren().clear();
            source.getChildren().add(null);
        });
    }

    /**
     * Method used to build server file system. This is implemented by adding a null child to folders, and listing all subdirs and subfiles when expanded using the MLSD command.
     * Also once the user closes the folder, it clears the list and adds the null child again.
     * The method is called after connecting (clicking the connect button)
     * @param root the server root
     */
    private void lazyLoadingServer(TreeItem<ServerFile> root) {
        // implement lazy loading for server
        // handle expansion events
        root.addEventHandler(TreeItem.branchExpandedEvent(), (TreeItem.TreeModificationEvent<ServerFile> event)  -> {
            // TreeItem<ServerFile> source = (TreeItem<ServerFile>) ((TreeItem.TreeModificationEvent<?>) event).getTreeItem(); 
            TreeItem<ServerFile> source = event.getTreeItem();

            if(source.getChildren().contains(null)) {
                ServerFile triggeredFileItem = source.getValue();
                appendText("Fetching children from server for: " + triggeredFileItem + ". Collapse and Open again to see updated changes");
                
                try {
                    // fetch the new list from the server: make sure pass the full path to mlsd command
                    ArrayList<String> subFiles = client.mlsd(getFullPath(source));
                    
                    if (subFiles != null && !subFiles.isEmpty()) {
                        // clear the dummy node
                        source.getChildren().clear();
                        for (String fileInfo : subFiles) {
                            ServerFile aServerFile = new ServerFile(fileInfo);
                            TreeItem<ServerFile> childNode = new TreeItem<>(aServerFile);
                            
                            source.getChildren().add(childNode);
                            
                            // continue to add null to subdirs
                            if (aServerFile.isDirectory()) {
                                childNode.getChildren().add(null);
                                serverDirNodeMap.put(getFullPath(childNode), childNode);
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
            // clear children and add dummy node back
            source.getChildren().clear();
            source.getChildren().add(null);
        });
    }

    /**
     * Method used to get the current dir of the server file system
     * @throws IOException failed to get the current dir of the server file system
     * @return the current dir on the server side
     */
    private String getCurrentDir() throws IOException{
            // 257<space>"<directory-name>"<space><commentary>
            // so we try to parse the directory-name
            // ": index 0
            // find the closing "
            String textContainsDir = client.pwd();
            int openQuote = 0;
            int closeQuote = textContainsDir.lastIndexOf("\"");
            return textContainsDir.substring(openQuote + 1, closeQuote);
    }

    /**
     * Method used to get the full path of the server side of one specific file.
     * This path, however, does NOT include the root
     * @param item the file to extract the path
     * @return the full path excluding the root
     */
    private String getFullPath(TreeItem<ServerFile> item) {
        String result = "";
        TreeItem<ServerFile> current = item;
        // edge case: the item is the root itself
        if(current == serverFiles.getRoot()) return result;
        while (current != serverFiles.getRoot()) {
            String parentDir = current.getValue().getName() + "/";
            result = parentDir + result;
            // move one level up
            current = current.getParent();
        }
        return result.substring(0, result.length() - 1); // discard the trailing "/"
    }

    /**
     * Method used to download a file from the server file system
     * @param fileName the file to get from the server file system. NOTE: fileName can be represented by the PATHNAME, not only its name
     * @throws IOException failed to download the file
     */
    private void implementGet(String fileName) throws IOException{
        // RULE: trailing "/" is tolerant for some servers, but here I explicitly avoid it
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
        appendText(file.toString());

        // deals if the file name is already existed
        int counter = 2;
        String coreName = newName;
        while(file.exists()) {
            // reject hidden files
            if(file.isHidden()){
                appendText("Downloading hidden files is not allowed!");
                return;
            }
            int lastPunktIdx = coreName.lastIndexOf(".");
            if(lastPunktIdx != -1){
                newName = coreName.substring(0, lastPunktIdx) + "(" + counter + ")" + coreName.substring(lastPunktIdx);
            }
            else newName = coreName + "(" + counter + ")";
            file = new File(defaultRootFile, newName);
            counter++;
        }
        
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(fileBytes);
        }
        
        // show user the current dir
        // String userDir = System.getProperty("user.dir");
        appendText("File is successfully mounted at: " + defaultPath);

        // check if the root is expanded -> only need to handle this if it's expanded
        if(clientFiles.getRoot().isExpanded()){
            appendText("Update in" + defaultPath + "!");
            File[] subfiles = defaultRootFile.listFiles();
            
            // added check for empty array otw it will disappear the triangle!
            if(subfiles != null && subfiles.length != 0){
                // clear the dir first to remove the dumm node (null)
                clientFiles.getRoot().getChildren().clear();
                for(File x : subfiles){
                    ClientFile aClientFile = new ClientFile(x);
                    TreeItem<ClientFile> childNode = new TreeItem<>(aClientFile);
                    clientFiles.getRoot().getChildren().add(childNode);
                    if(aClientFile.getFile().isDirectory()){
                        childNode.getChildren().add(null);
                    }
                }
            }
        }
    }

    /**
     * Method used to upload a file from the client file system to server file system
     * @param fileName the file to put to the server file system. NOTE: fileName can be represented by the PATHNAME, not only its name
     * @throws IOException failed to upload the file
     */
    private void implementPut(String fileName) throws IOException{
        // RULE: trailing "/" is tolerant for some servers, but here I explicitly avoid it
        if(fileName.endsWith("/")){
            appendText("No trailing / please!");
            return;
        }
        appendText(fileName);

        // create a file passing the fileName to get the name at the end
        // File desiredFile;
        if(fileName.equals("")){
            appendText("Please input a file!");
            return;
        }

        if(pickedClientFile != null){
            File file = pickedClientFile.getFile();
            // still need to handle if this is a dir name, not a file name
            if(file.isDirectory()){
                appendText("'" + pickedClientFile + "' is a directory. Please choose a file to upload.");
                commandLineInput.clear();
                return;
            }

            if(file.isHidden()){
                appendText("Downloading hidden files is not allowed!");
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
            // client.put(file.getName(), fileContents);
            boolean putSuccessful = client.put(fileName, fileContents);

            // Update the server tree when put is successful
            if(putSuccessful){
                // update the tree if it's expanded
                updateChangedDirServer(fileName);
            }
        }
        else{
            appendText("Please select a file by selecting it in the client file system!");
        }
    }

    /**
     * Method used to log messages to the log area in the UI
     * @param text text to display on the log area
     */
    private void appendText(String text) {
        Platform.runLater(() -> logMess.appendText(text + "\n"));
    }

    /**
     * Method used to log messages from other classes to the log area in the UI
     * @param message message to display on the log area
     */
    @Override
    public void onLog(String message) {
        appendText(message);
    }

}
