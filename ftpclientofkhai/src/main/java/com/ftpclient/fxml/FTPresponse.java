package com.ftpclient.fxml;

/**
 * Class represents a response from an FTP server
 */
public class FTPResponse {
    // The goal is to parse the code into smaller parts to handle them better
	private int code;
	private String message;
	// Here we treat the first line of a multiline response as incomplete
	// and therefore have to fill it step by step
	private boolean completed;
	private boolean multiline; // ! may be deprecated
	private LogListener listener;
	
	// constructor: where we parse the server's messages
	FTPResponse(String rep, LogListener cc){
		if(rep == null) { // null only happens when the server physically closes the connection
			code = -1;
			message = "nothing - connection lost from the server";
			completed = false;
			multiline = false;
		}
		else {
			code = Integer.parseInt(rep.substring(0,3));
			message = rep.substring(3).trim();
			if(message.charAt(0) == '-') {
				multiline = true;
				completed = false;
				message = message.substring(1);
			}
			else {
				completed = true;
				multiline = false;
			}
		}
		listener = cc;

		//
	}
	
	// getters
	public int getCode() {
		return code;
	}
	
	public String getMessage() {
		return message;
	}
	
	/**
	 * Method used to tell if a response is positive
	 * @return true if successful operation, false otherwise
	 */
	public boolean isSuccess() {
		int[] success = {125, 150, 200, 226, 230, 250, 257, 331, 350}; // code that signals successful operations
		for(int num : success) {
			if(num == code) return true;
		}
		return false;
	}
	
	// ! just like the multiline field: may be deprecated
	public boolean isMultiline() {
		return multiline;
	}
	
	// checker for completeness
	public boolean isCompleted() {
		return completed;
	}
	
	/**
	 * Method used to handle a multiline response. It adds up line by line to get the full message
	 * @param line one line from the server's response
	 */
	public void addLine(String line) {
		if(line == null) {
			listener.onLog("Null String when adding lines of server response. Check again! Likely the server cuts the connection!");
			completed = true;
			return;
		}
		
		// the end is defined as a code followed by a space
		String testEnd = line.length() >= 4 ? line.substring(0,4) : "";
		String codeStr = String.valueOf(code) + " "; // adding space to match the format in RFC959: 3 digits followed by SP
		if(testEnd.equals(codeStr)) {
			message = message + System.lineSeparator() + line.substring(3).trim();
			completed = true;
		}
		else {
			message = message + System.lineSeparator() + line;
		}
	}
}
