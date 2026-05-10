// package com.ftpclient.fxml;

// import java.io.ByteArrayOutputStream;
// import java.io.File;
// import java.io.FileInputStream;
// import java.io.FileOutputStream;
// import java.io.IOException;
// import java.util.ArrayList;
// import java.util.Scanner;

// public class FTPClient {
//     public static void main(String[] args) {
//         try {
// 			ControlConnection client = new ControlConnection("localhost", 21);
// 			Scanner keyboard = new Scanner(System.in);
			
// 			// connect to the server
// 			client.connect();
			
// //			System.out.println("Enter your username: ");
// //			String username = keyboard.nextLine();
// //			System.out.println("Enter your password: ");
// //			String password = keyboard.nextLine();
// //			client.login(username, password);
			
// 			client.login("anonymous", "hi");
// ////			client.enterPASVmode();
// //			
// //			DataConnection dataCon = client.enterPASVmode();
// //			dataCon.connect();
// //			FTPresponse huhu = client.sendCommand("LIST");
// //			System.out.println(huhu.getMessage());
			
			
// 			ArrayList<String> test = null;
// 			while(true) {
// 				String input = keyboard.nextLine();
// 				if(input.equals("bye")) break;
// 				else if(input.equals("pwd")) {
// 					client.pwd();
// 				}
// 				else if(input.length() >= 3 && input.substring(0,2).equals("ls")) {
// 					test = client.ls(input.substring(3));
// 				}
// 				else if(input.equals("ls")) {
// 					test = client.ls("");
// 				}
// 				else if(input.length() >= 4 && input.substring(0,3).equals("cwd")) {
// 					client.cwd(input.substring(4));
// 				}
// 				else if(input.length() >= 4 && input.substring(0,3).equals("get")) {
// 					String fileName = input.substring(4).equals("") ? "default_name" : input.substring(4);
// 					byte[] fileBytes = client.get(fileName);
// 					if(fileBytes == null) {
// 						continue; // already print info in ControlConnection
// 					}
// 					System.out.println("PLease enter your prefered file name(enter to skip): ");
// 					String newName = keyboard.nextLine();
// 					if(newName.equals("")) newName = fileName;
// 					File file = new File(newName);
// 					if(file.exists()) {
// 						System.out.println("File name is already chosen. Try repeat the process with a different name!");
// 						continue;
// 					}
// 					else {
// 						FileOutputStream fos = new FileOutputStream(newName);
// 			            fos.write(fileBytes);
// 			            fos.close();
			            
// 			            // Show user the current dir
// 			            String currentDir = System.getProperty("user.dir");
// 			            System.out.println("File is successfully mounted at: " + currentDir);
// 					}
		            		
// 				}
// 				else if(input.length() >= 4 && input.substring(0,3).equals("put")) {
// 					String fileName = input.substring(4).equals("") ? "default_name" : input.substring(4);
// 					File file = new File(fileName);
// 					if(file.exists()) {
// 						FileInputStream fis = new FileInputStream(file);
			            
// 			            ByteArrayOutputStream byteArr = new ByteArrayOutputStream();
// 			    		int dataBytes = fis.read();
// 			    		while(dataBytes != -1) {
// 			    			byteArr.write(dataBytes);
// 			    			dataBytes = fis.read();
// 			    		}
// 			    		byte[] fileContents = byteArr.toByteArray();
// 			            fis.close();
			            
			            
// 		            	client.put(fileName, fileContents);			            
						
// 					}
// 					else {
// 						System.out.println("File not existed. Try another file!");
// 						continue;
// 					} 
// 				}
// 				else if(input.length() >= 6 && input.substring(0,5).equals("mkdir")) {
// 					client.mkdir(input.substring(6));
// 				}
// 				else if(input.length() >= 6 && input.substring(0,5).equals("rmdir")) {
// 					client.rmdir(input.substring(6));
// 				}
// 				else if(input.length() >= 7 && input.substring(0,6).equals("delete")) {
// 					client.delete(input.substring(7));
// 				}
// 			}
			
// //			System.out.println("Test ArrayList");
// //			if(test != null) {
// //				for(int i = 0; i < test.size(); i++) {
// //					System.out.println(test.get(i));
// //				}
// //			}
			
			
// 			client.disconnect();
//             keyboard.close();
// 		} catch(IOException e) {
// 			e.printStackTrace();
// 		}
// }
// }
    
// ! deprecated