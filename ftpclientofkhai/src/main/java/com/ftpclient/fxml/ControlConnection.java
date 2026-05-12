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
	private FTPresponse sendCommand(String command) throws IOException {
		
		netOut.write(command + "\r\n");
		netOut.flush();
		
		FTPresponse result = new FTPresponse(netIn.readLine(), listener);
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
		controlSocket.setSoTimeout(50000);;
		
		// Set up input/output streams
		netIn = new BufferedReader(new InputStreamReader(controlSocket.getInputStream()));
		netOut = new BufferedWriter(new OutputStreamWriter(controlSocket.getOutputStream()));
		
		String text = netIn.readLine();
		FTPresponse welcome = new FTPresponse(text, listener);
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
		FTPresponse response = sendCommand("USER " + username);
		
		listener.onLog(response.getMessage());
		if(response.isSuccess()) {
			FTPresponse output = sendCommand("PASS " + password);
			listener.onLog(output.getMessage());
			if(output.isSuccess()) return true;
		}
		return false;
	}
	
	public void disconnect() throws IOException{
			isConnected = false;

			FTPresponse endRep = sendCommand("QUIT");
			listener.onLog(endRep.getMessage());
			netIn.close();
			netOut.close();
			controlSocket.close();

			netIn = null;
			netOut = null;
			controlSocket = null;	
	}
	
	public FTPresponse pwd() throws IOException {
		return sendCommand("PWD");
		// listener.onLog(rep.getMessage());
	}
	
	public FTPresponse cwd(String path) throws IOException {
		return sendCommand("CWD " + path);
		// listener.onLog(rep.getMessage());
	}
	
	private DataConnection enterPASVmode() throws IOException{
		FTPresponse rep = sendCommand("PASV");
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
		FTPresponse seeList = sendCommand("LIST " + pathname);;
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
			FTPresponse finalRep = new FTPresponse(netIn.readLine(), listener);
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
		FTPresponse binaryRequest = sendCommand("TYPE I");
		if(binaryRequest.isSuccess()) listener.onLog("Successfully set to binary mode!");
	}
	
	public byte[] get(String remoteFile) throws IOException{
		setBinaryMode();
		DataConnection dataCon = enterPASVmode();
		dataCon.connect();
		FTPresponse downloadRep = sendCommand("RETR " + remoteFile);
		listener.onLog(Integer.toString(downloadRep.getCode())); // should be 150 or 125
		if(downloadRep.isSuccess()) {
			byte[] result = dataCon.readAllBytes();
			dataCon.disconnect();
			FTPresponse finalRep = new FTPresponse(netIn.readLine(), listener);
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
	public void put(String remoteFile, byte[] data) throws IOException{
		setBinaryMode();
		DataConnection dataCon = enterPASVmode();
		dataCon.connect();
		FTPresponse uploadRep = sendCommand("STOR " + remoteFile);
		listener.onLog(Integer.toString(uploadRep.getCode())); // should be 150 or 125
		if(uploadRep.isSuccess()) {
			dataCon.writeAllBytes(data);
			dataCon.disconnect();
			FTPresponse finalRep = new FTPresponse(netIn.readLine(), listener);
			listener.onLog(Integer.toString(finalRep.getCode())); // should be 226
			listener.onLog("Successfully upload the file to server!");
		}
		else {
			listener.onLog(uploadRep.getMessage() + " -> Closing the data connection");
			dataCon.disconnect();
		}
	}
	
	public void delete(String remoteFile) throws IOException{
		FTPresponse rep = sendCommand("DELE " + remoteFile);
		listener.onLog(rep.getMessage());
	}
	
	public void mkdir(String dirname) throws IOException{
		FTPresponse rep = sendCommand("MKD " + dirname);
		listener.onLog(rep.getMessage());
	}
	
	public void rmdir(String dirname) throws IOException{
		FTPresponse rep = sendCommand("RMD " + dirname);
		listener.onLog(rep.getMessage());
	}
	
    public boolean isConnected(){
        return isConnected;
    }

	// ! NLST command for UI
	public ArrayList<String> nlst(String pathname) throws IOException {
		DataConnection dataCon = enterPASVmode();
		dataCon.connect();
		FTPresponse seeList = sendCommand("NLST " + pathname);;
		listener.onLog(Integer.toString(seeList.getCode())); // should be 150
		if(seeList.isSuccess()) {
			ArrayList<String> result = dataCon.readAllText();
			dataCon.disconnect();
			FTPresponse finalRep = new FTPresponse(netIn.readLine(), listener);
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
		FTPresponse seeList = sendCommand("MLSD " + pathname);;
		listener.onLog(Integer.toString(seeList.getCode())); // should be 150
		if(seeList.isSuccess()) {
			ArrayList<String> result = dataCon.readAllText();
			dataCon.disconnect();
			FTPresponse finalRep = new FTPresponse(netIn.readLine(), listener);
			listener.onLog(Integer.toString(finalRep.getCode())); // should be 226
			return result;
		}
		else {
			listener.onLog(seeList.getMessage() + " -> Closing the data connection");
			dataCon.disconnect();
			return null;
		}
		
	}
	
//	public static void main(String[] args) {
//		// TODO Auto-generated method stub
//
//	}
}

