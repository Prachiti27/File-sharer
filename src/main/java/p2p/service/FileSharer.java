package p2p.service;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;

import p2p.utils.UploadUtils;

public class FileSharer {
    private HashMap<Integer, String> availableFiles;
    
    public FileSharer() {
        availableFiles = new HashMap<>();
    }

    public int offerFile(String filePath) {
        int port;
        while(true) {
            port = UploadUtils.generateCode();
            if(!availableFiles.containsKey(port)) {
                availableFiles.put(port, filePath);
                return port;
            }
        }
    }

    public void startFileServer(int port) {
        String filePath = availableFiles.get(port);
        if (filePath == null) {
            System.out.Println("NO file is associated with port: "+port);
            return;
        }

        try (ServerSocket serverSocket = new ServerSocket(port)) {
            System.out.println("Serving file "+ new File(filePath).getName() + "on port "+port);
            Socket clienSocket = serverSocket.accept();
            System.out.println("Client connection: "+clienSocket.getInetAddress());
            new Thread(new FileSenderHandler(clienSocket, filePath)).start();
        }catch (IOException ex) {
            System.err.println("Error handling file server on port: "+port);
        }
    }

    private static class FileSenderHandler implements Runnable{
        
        private final Socket clienSocket;
        private final String filePath;

        public FileSenderHandler(Socket clientSocket, String filePath) {
            this.clientSocket = clientSocket;
            this.filePath = filePath;
        }

        @Override
        public void run(){
            try(FileInputStream fis = new FileInputStream(filePath)) {
                OutputStream oos = clienSocket.getOutputStream(filePath);
                String fileName = new File(filePath).getName();
                String header = "Filename: "+fileName+"\n";
                oos.write(header.getBytes());

                byte[] buffer = new byte[4096];
                int byteRead;
                while((byteRead = fis.read(buffer)) != -1) {
                    oos.write(buffer, 0, byteRead);
                } 
                System.out.println("File "+fileName+" sent to "+clienSocket.getInetAddress());
            }catch(Exception ex) {
                System.err.println("Error sending file to client "+ex.getMessage());
            }finally {
                try{
                    clienSocket.close();
                }catch(Exception ex) {
                    System.err.println("Error closing socket: "+ex.getMessage());
                }
            }
        }
    }
}
