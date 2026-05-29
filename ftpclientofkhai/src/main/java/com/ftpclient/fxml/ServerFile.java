package com.ftpclient.fxml;

/**
 * Class represents a file on the server file system.
*/
public class ServerFile {
    private String name;
    private String type;

    public ServerFile(String mlsdLine){
        // format mlsd returned: facts SP pathname CRLF
        // for example: type=dir;modify=20260325020610;perms=cplemfd; mammam
        // extract the file name(for example mammam)
        int lastSemiColon = mlsdLine.lastIndexOf(";");
        name = mlsdLine.substring(lastSemiColon + 2); // skip ; and the space

        // extract the type
        // seek type= (for FileZilla), or Type= (for test.rebex.net), or maybe TYPE I dont know:(
        String lowercaseMlsdLine = mlsdLine.toLowerCase();
        int typePattern = lowercaseMlsdLine.indexOf("type=");
        int typeSemiColon = mlsdLine.indexOf(";", typePattern);
        type = mlsdLine.substring(typePattern + 5, typeSemiColon);       
    }

    // make a constructor for root /
    public ServerFile(){
        name = "/";
        type = "dir";
    }

    public String getName(){
        return name;
    }

    public String getType(){
        return type;
    }

    public boolean isDirectory(){
        return type.equals("dir");
    }

    @Override
    public String toString() {
        return name;
    }
}
