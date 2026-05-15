package com.ftpclient.fxml;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.util.ArrayList;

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
	
	// return response upon sending
	private FTPResponse sendCommand(String command) throws IOException {
		
		netOut.write(command + "\r\n");
		netOut.flush();
		
		FTPResponse result = new FTPResponse(netIn.readLine(), listener);
		while(!result.isCompleted()) {
			result.addLine(netIn.readLine());
		}
		return result;
	}
		
	public void setConnected(boolean state) {
		isConnected = state;
	}
	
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
	
	public String pwd() throws IOException {
		FTPResponse rep =  sendCommand("PWD");
		// listener.onLog(rep.getMessage());
		return rep.getMessage();
	}
	
	public String cwd(String path) throws IOException {
		FTPResponse rep = sendCommand("CWD " + path);
		// listener.onLog(rep.getMessage());
		return rep.getMessage();
	}
	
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
	
	public ArrayList<String> ls(String pathname) throws IOException {
		DataConnection dataCon = enterPASVmode();
		dataCon.connect();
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
			dataCon.disconnect();
			FTPResponse finalRep = new FTPResponse(netIn.readLine(), listener);
			listener.onLog(Integer.toString(finalRep.getCode())); // should be 226
			return result;
		}
		else {
			listener.onLog(seeList.getMessage() + " -> Closing the data connection");
			dataCon.disconnect();
			return null;
		}
		
	}
	
	private void setBinaryMode() throws IOException {
		FTPResponse binaryRequest = sendCommand("TYPE I");
		if(binaryRequest.isSuccess()) listener.onLog("Successfully set to binary mode!");
	}
	
	public byte[] get(String remoteFile) throws IOException{
		setBinaryMode();
		DataConnection dataCon = enterPASVmode();
		dataCon.connect();
		FTPResponse downloadRep = sendCommand("RETR " + remoteFile);
		listener.onLog(Integer.toString(downloadRep.getCode())); // should be 150 or 125
		if(downloadRep.isSuccess()) {
			byte[] result = dataCon.readAllBytes();
			dataCon.disconnect();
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
			dataCon.disconnect();
			return null;
		}
	}
	
	// If the file specified in the pathname exists at the server site, then its contents shall
    // be replaced by the data being transferred. (RFC959)
	public boolean put(String remoteFile, byte[] data) throws IOException{
		setBinaryMode();
		DataConnection dataCon = enterPASVmode();
		dataCon.connect();
		FTPResponse uploadRep = sendCommand("STOR " + remoteFile);
		listener.onLog(Integer.toString(uploadRep.getCode())); // should be 150 or 125
		if(uploadRep.isSuccess()) {
			dataCon.writeAllBytes(data);
			dataCon.disconnect();
			FTPResponse finalRep = new FTPResponse(netIn.readLine(), listener);
			listener.onLog(Integer.toString(finalRep.getCode())); // should be 226
			listener.onLog("Successfully upload the file to server!");
			return true;
		}
		else {
			listener.onLog(uploadRep.getMessage() + " -> Closing the data connection");
			dataCon.disconnect();
			return false;
		}
	}
	
	public boolean delete(String remoteFile) throws IOException{
		FTPResponse rep = sendCommand("DELE " + remoteFile);
		listener.onLog(rep.getMessage());
		return rep.isSuccess();
	}
	
	public boolean mkdir(String dirname) throws IOException{
		FTPResponse rep = sendCommand("MKD " + dirname);
		listener.onLog(rep.getMessage());
		return rep.isSuccess();
	}
	
	public boolean rmdir(String dirname) throws IOException{
		FTPResponse rep = sendCommand("RMD " + dirname);
		listener.onLog(rep.getMessage());
		return rep.isSuccess();
	}
	
    public boolean isConnected(){
        return isConnected;
    }

	// ! NLST command for UI
	public ArrayList<String> nlst(String pathname) throws IOException {
		DataConnection dataCon = enterPASVmode();
		dataCon.connect();
		FTPResponse seeList = sendCommand("NLST " + pathname);;
		listener.onLog(Integer.toString(seeList.getCode())); // should be 150
		if(seeList.isSuccess()) {
			ArrayList<String> result = dataCon.readAllText();
			dataCon.disconnect();
			FTPResponse finalRep = new FTPResponse(netIn.readLine(), listener);
			listener.onLog(Integer.toString(finalRep.getCode())); // should be 226
			return result;
		}
		else {
			listener.onLog(seeList.getMessage() + " -> Closing the data connection");
			dataCon.disconnect();
			return null;
		}
		
	}

	// MLSD command for UI: defined in RFC 3659
	public ArrayList<String> mlsd(String pathname) throws IOException {
		DataConnection dataCon = enterPASVmode();
		dataCon.connect();
		FTPResponse seeList = sendCommand("MLSD " + pathname);;
		listener.onLog(Integer.toString(seeList.getCode())); // should be 150
		if(seeList.isSuccess()) {
			ArrayList<String> result = dataCon.readAllText();
			dataCon.disconnect();
			FTPResponse finalRep = new FTPResponse(netIn.readLine(), listener);
			listener.onLog(Integer.toString(finalRep.getCode())); // should be 226
			return result;
		}
		else {
			listener.onLog(seeList.getMessage() + " -> Closing the data connection");
			dataCon.disconnect();
			return null;
		}
		
	}
}

