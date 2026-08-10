package com.ftpclient.fxml;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.Socket;
import java.util.ArrayList;

/**
 * Class represents the data connection to transfer data between an FTP server and a client
 */
public class DataConnection {
    private String host;
	private int port;
	private Socket dataSocket;
	//private BufferedReader dataIn;
	private BufferedInputStream dataIn;
	private BufferedOutputStream dataOut;
	private LogListener listener;
	
	// constructor
	DataConnection(String pasvRep, LogListener cc) throws IOException{
		if(pasvRep == null) {
			throw new IOException("null string from passive respones. Check!");
		}
		// note that PASV reponses may differ based on FTP servers
		// therefore we try to extract h1,h2,h3,h4,p1,p2 from the string
		
		// task: parse (127,0,0,1,248,177) given noises in the response
		// step: find a digit, then start to count the comma
		String result = null;
		int commaCount = 0;
		int startIdx = 0;
		int endIdx = 0;
		// search from the very last to the first, since documents mentioned it usually at the bottom
		for(int i = pasvRep.length() -1; i >= 0; i--) {
			if(Character.isDigit(pasvRep.charAt(i))) {
//						listener.onLog(pasvRep.charAt(i));
				startIdx = i; // will slide down below
				endIdx = i;
				// now count the number of commas
				while(startIdx >= 0) {
					Character temp = pasvRep.charAt(startIdx);
					if(temp == ',') commaCount++;
					if(!Character.isDigit(temp) && temp != ',') break;
					startIdx--;
				}
//						listener.onLog(commaCount);
//						listener.onLog(Character.isDigit(pasvRep.charAt(++startIdx)));
				// check if find a valid format h1,h2,h3,h4,p1,p2: 5 commas and the char at startIdx + 1 must be a digit
				if(commaCount == 5 && Character.isDigit(pasvRep.charAt(++startIdx))) {
					result = pasvRep.substring(startIdx, endIdx + 1);
					break;
				}
				else {
					commaCount = 0; // reset if not true
				}
			}
		}
		if(result == null) {
			throw new IOException("null string from result variable. Check!");
		}
		String[] parsed = result.split(",");
			
		
		// get the host
		String[] ip = new String[4];
		System.arraycopy(parsed, 0, ip, 0, 4);
		host = String.join(".", ip);
		
		// get the port
		int len = parsed.length;
		int p1 = Integer.parseInt(parsed[len-2]);
		int p2 = Integer.parseInt(parsed[len-1]);
		port = p1 * 256 + p2; // the last two indices

		listener = cc;
	}
	
	/**
	 * Connect to the socket that the server provides in response to PASV command
	 * @throws IOException failed to connect to the socket
	 */
	public void connect() throws IOException {
		// create the socket
		dataSocket = new Socket(host, port);
		dataSocket.setSoTimeout(5000);
		
        // 2. Set up input/output streams
		dataIn = new BufferedInputStream(dataSocket.getInputStream());
		dataOut = new BufferedOutputStream(dataSocket.getOutputStream());
	}

	/**
	 * Method used to extract all messages from the FTP server and return an array list of strings
	 * @throws IOException failed to read the contents
	 * @return an array list of strings from the server's response
	 */
	public ArrayList<String> readAllText() throws IOException {
		// Indirect (bridged) Decorating
		BufferedReader dataListIn = new BufferedReader(new InputStreamReader(dataIn));
		String file = dataListIn.readLine();
		ArrayList<String> result = new ArrayList<>();
		while(file != null) {
			listener.onLog(file);
			result.add(file);
			
			// move on to the next file
			file = dataListIn.readLine();
		}
		return result;
	}
	
	/**
	 * Method used to extract all messages from the FTP server and return file contents
	 * @throws IOException failed to read the contents
	 * @return a byte array
	 */
	public byte[] readAllBytes() throws IOException {
		try (ByteArrayOutputStream byteArr = new ByteArrayOutputStream()) {
			byte[] buffer = new byte[8192];
			int bytesRead;
			while ((bytesRead = dataIn.read(buffer)) != -1) {
				byteArr.write(buffer, 0, bytesRead);
			}
			return byteArr.toByteArray();
		}
	}
	
	/**
	 * Method used to send file contents to the FTP server
	 * @param fileContents the byte array containing the file contents
	 * @throws IOException failed to send to the FTP server
	 */
	public void writeAllBytes(byte[] fileContents) throws IOException {
		dataOut.write(fileContents, 0, fileContents.length);
		dataOut.flush();
	}
	
	/**
	 * Method used to disconnect the data connection
	 * @throws IOException failed to disconnect the data connection
	 */
	public void disconnect() throws IOException {
		dataOut.close();
		dataIn.close();
		dataSocket.close();

		dataOut = null;
		dataIn = null;
		dataSocket = null;
	}
}
