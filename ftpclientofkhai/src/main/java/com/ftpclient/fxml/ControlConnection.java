package com.ftpclient.fxml;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.util.ArrayList;

/**
 * Class represents the control connection when using FTP protocol. This is used mainly to send commands to FTP servers
 */
public class ControlConnection {
    private String host;
	private int port;
	private Socket controlSocket;
	private BufferedReader netIn;
	private BufferedWriter netOut;
    private boolean isConnected;
	private LogListener listener;
	
	// constructor
	ControlConnection(String h, int p, LogListener cc){
		host = h;
		port = p;
        isConnected = false;
		listener = cc;
	}
	
	/**
	 * Method used to send FTP commands, deal with multiline if it exists and return the FTP response
	 * @param command the command to send to the FTP server
	 * @throws IOException failed to send the command
	 * @return the response from the server
	 */
	private FTPResponse sendCommand(String command) throws IOException {
		
		netOut.write(command + "\r\n");
		netOut.flush();
		
		FTPResponse result = new FTPResponse(netIn.readLine(), listener);
		while(!result.isCompleted()) {
			result.addLine(netIn.readLine());
		}
		return result; // return response upon sending
	}
	
	/**
	 * Method used to connect to the FTP server
	 * @throws IOException connection failed
	 */
	public void connect() throws IOException {
		
		// create the socket
		controlSocket = new Socket(host, port);
		controlSocket.setSoTimeout(50000);
		
		// Set up input/output streams
		netIn = new BufferedReader(new InputStreamReader(controlSocket.getInputStream()));
		netOut = new BufferedWriter(new OutputStreamWriter(controlSocket.getOutputStream()));
		
		String text = netIn.readLine();
		FTPResponse welcome = new FTPResponse(text, listener);
		//listener.onLog(text);
		while(!welcome.isCompleted()) {
//				listener.onLog(text);
			text = netIn.readLine();
			welcome.addLine(text);
		}
		listener.onLog(welcome.getMessage());
		isConnected = true;
//			listener.onLog(text);
            
	}
	
	/**
	 * Method used to login to an account
	 * @param username username of the account
	 * @param password password of the account
	 * @throws IOException failed to login to the account
	 * @return true if login successful, false otherwise
	 */
	public boolean login(String username, String password) throws IOException {
		FTPResponse response = sendCommand("USER " + username);
		listener.onLog(response.getMessage());

		if(response.isSuccess()) {
			FTPResponse output = sendCommand("PASS " + password);
			listener.onLog(output.getMessage());
			if(output.isSuccess()) return true;
		}
		return false;
	}
	
	/**
	 * Method used to disconnect from the FTP server
	 * @throws IOException disconnection failed
	 */
	public void disconnect() throws IOException{
			isConnected = false;

			FTPResponse endRep = sendCommand("QUIT");
			listener.onLog(endRep.getMessage());
			netIn.close();
			netOut.close();
			controlSocket.close();

			netIn = null;
			netOut = null;
			controlSocket = null;	
	}
	
	/**
	 * Method used to send PWD command to the FTP server
	 * @throws IOException failed to send the command
	 * @return the message from the server
	 */
	public String pwd() throws IOException {
		FTPResponse rep =  sendCommand("PWD");
		// listener.onLog(rep.getMessage());
		return rep.getMessage();
	}
	
	/**
	 * Method used to send CWD command to the FTP server
	 * @param path the path to change to
	 * @throws IOException failed to send the command
	 * @return the message from the server
	 */
	public String cwd(String path) throws IOException {
		FTPResponse rep = sendCommand("CWD " + path);
		// listener.onLog(rep.getMessage());
		return rep.getMessage();
	}
	
	/**
	 * Method used to enter PASV mode and create a data connection
	 * @throws IOException failed to send the command
	 * @return the data connection
	 */
	private DataConnection enterPASVmode() throws IOException{
		FTPResponse rep = sendCommand("PASV");
		listener.onLog(rep.getMessage());
//		listener.onLog(rep.getCode());
		if(rep.getCode() == 227) {
			return new DataConnection(rep.getMessage(), listener);
		}
		else {
			listener.onLog(Integer.toString(rep.getCode()));
			throw new IOException("Null returned in enterPASVmode()!");
		}
	}
	
	/**
	 * Method used to send LIST command to the FTP server
	 * @param pathname the pathname to list
	 * @throws IOException failed to send the message
	 * @return the list of entries parsed from the server's response
	 */
	public ArrayList<String> ls(String pathname) throws IOException {
		DataConnection dataCon = enterPASVmode();
		dataCon.connect();

		try {
			FTPResponse seeList = sendCommand("LIST " + pathname);;
	//		if(pathname == null) {
	//			seeList = sendCommand("LIST");
	//		}
	//		else {
	//			seeList = sendCommand("LIST " + pathname);
	//		}
			listener.onLog(Integer.toString(seeList.getCode())); // should be 150
			if(seeList.isSuccess()) {
				ArrayList<String> result = dataCon.readAllText();
				FTPResponse finalRep = new FTPResponse(netIn.readLine(), listener);
				listener.onLog(Integer.toString(finalRep.getCode())); // should be 226
				return result;
			}
			else {
				listener.onLog(seeList.getMessage() + " -> Closing the data connection");
				return null;
			}
		} finally {
			dataCon.disconnect();
		}
	}
	
	/**
	 * Method used to enter binary mode for reliable data transfer
	 * @throws IOException failed to send the message
	 */
	private void setBinaryMode() throws IOException {
		FTPResponse binaryRequest = sendCommand("TYPE I");
		if(binaryRequest.isSuccess()) listener.onLog("Successfully set to binary mode!");
	}
	
	/**
	 * Method used to send RETR to the FTP server
	 * @param remoteFile the file to download from the server
	 * @throws IOException failed to send the command
	 * @return the file contents in byte array
	 */
	public byte[] get(String remoteFile) throws IOException{
		setBinaryMode();
		DataConnection dataCon = enterPASVmode();
		dataCon.connect();
		try {
			
			FTPResponse downloadRep = sendCommand("RETR " + remoteFile);
			listener.onLog(Integer.toString(downloadRep.getCode())); // should be 150 or 125
			if(downloadRep.isSuccess()) {
				byte[] result = dataCon.readAllBytes();
				//dataCon.disconnect();
				FTPResponse finalRep = new FTPResponse(netIn.readLine(), listener);
				listener.onLog(Integer.toString(finalRep.getCode())); // should be 226

				// continue checking: because it can still accept a dir which is later declined
				if(finalRep.isSuccess()) {
	//				listener.onLog(Arrays.toString(result));
					return result;
				}
				else {
					listener.onLog(finalRep.getMessage() + " -> Closing the data connection");
					return null;
				}
			}
			else {
				listener.onLog(downloadRep.getMessage() + " -> Closing the data connection. Not succeed at all!");
				//dataCon.disconnect();
				return null;
			}
		} finally {
			dataCon.disconnect();
		}
	}
	
	/**
	 * Method used to send STOR to the FTP server
	 * @param remoteFile the file name to upload to the server
	 * @param data the byte contents to upload to the server
	 * @throws IOException failed to send the command
	 * @return true if successful operation, false otherwise
	 */
	public boolean put(String remoteFile, byte[] data) throws IOException{
		// If the file specified in the pathname exists at the server site, then its contents shall
    	// be replaced by the data being transferred. (RFC959)
		setBinaryMode();
		DataConnection dataCon = enterPASVmode();
		dataCon.connect();
		try {
			
			FTPResponse uploadRep = sendCommand("STOR " + remoteFile);
			listener.onLog(Integer.toString(uploadRep.getCode())); // should be 150 or 125
			if(uploadRep.isSuccess()) {
				dataCon.writeAllBytes(data);
				//dataCon.disconnect();
				FTPResponse finalRep = new FTPResponse(netIn.readLine(), listener);
				listener.onLog(Integer.toString(finalRep.getCode())); // should be 226
				listener.onLog("Successfully upload the file to server!");
				return true;
			}
			else {
				listener.onLog(uploadRep.getMessage() + " -> Closing the data connection");
				//dataCon.disconnect();
				return false;
			}
		} finally {
			dataCon.disconnect();
		}
	}
	
	/**
	 * Method used to send DELE command to the FTP server
	 * @throws IOException failed to send the command
	 * @param remoteFile the file to delete
	 * @return true if successful operation, false otherwise
	 */
	public boolean delete(String remoteFile) throws IOException{
		FTPResponse rep = sendCommand("DELE " + remoteFile);
		listener.onLog(rep.getMessage());
		return rep.isSuccess();
	}
	
	/**
	 * Method used to send MKD command to the FTP server
	 * @throws IOException failed to send the command
	 * @param dirname the dir to create
	 * @return true if successful operation, false otherwise
	 */
	public boolean mkdir(String dirname) throws IOException{
		FTPResponse rep = sendCommand("MKD " + dirname);
		listener.onLog(rep.getMessage());
		return rep.isSuccess();
	}
	
	/**
	 * Method used to send RMD command to the FTP server
	 * @throws IOException failed to send the command
	 * @param dirname the dir to delete. It must be empty for successful operation
	 * @return true if successful operation, false otherwise
	 */
	public boolean rmdir(String dirname) throws IOException{
		FTPResponse rep = sendCommand("RMD " + dirname);
		listener.onLog(rep.getMessage());
		return rep.isSuccess();
	}

	/**
	 * Method used to send NLST command to the FTP server
	 * @param pathname the pathname to list
	 * @throws IOException failed to send the message
	 * @return the list of entries(file name only) parsed from the server's response
	 */
	// ! NLST command for UI
	public ArrayList<String> nlst(String pathname) throws IOException {
		DataConnection dataCon = enterPASVmode();
		dataCon.connect();
		try {
			
			FTPResponse seeList = sendCommand("NLST " + pathname);;
			listener.onLog(Integer.toString(seeList.getCode())); // should be 150
			if(seeList.isSuccess()) {
				ArrayList<String> result = dataCon.readAllText();
				//dataCon.disconnect();
				FTPResponse finalRep = new FTPResponse(netIn.readLine(), listener);
				listener.onLog(Integer.toString(finalRep.getCode())); // should be 226
				return result;
			}
			else {
				listener.onLog(seeList.getMessage() + " -> Closing the data connection");
				//dataCon.disconnect();
				return null;
			}
		} finally {
			dataCon.disconnect();
		}
	}

	/**
	 * Method used to send MLSD command to the FTP server. MLSD is defined in RFC 3659
	 * @param pathname the pathname to list
	 * @throws IOException failed to send the message
	 * @return the list of entries(in a structured order) parsed from the server's response
	 */
	public ArrayList<String> mlsd(String pathname) throws IOException {
		DataConnection dataCon = enterPASVmode();
		dataCon.connect();
		try {
			
			FTPResponse seeList = sendCommand("MLSD " + pathname);;
			listener.onLog(Integer.toString(seeList.getCode())); // should be 150
			if(seeList.isSuccess()) {
				ArrayList<String> result = dataCon.readAllText();
				//dataCon.disconnect();
				FTPResponse finalRep = new FTPResponse(netIn.readLine(), listener);
				listener.onLog(Integer.toString(finalRep.getCode())); // should be 226
				return result;
			}
			else {
				listener.onLog(seeList.getMessage() + " -> Closing the data connection");
				//dataCon.disconnect();
				return null;
			}
		} finally {
			dataCon.disconnect();
		}
		
	}

	public void setConnected(boolean state) {
		isConnected = state;
	}

	public boolean isConnected(){
        return isConnected;
    }
}
