import java.io.* ;
import java.net.* ;
import java.util.* ;

public final class WebServer
{
	public static void main(String argv[]) throws Exception
	{
		// Set the port number.
		int port = 6789;

		// Establish the listen socket.
      	ServerSocket listenSocket = new ServerSocket(port);
      	System.out.println("Web server running on port" + port);

		// Process HTTP service requests in an infinite loop.
		while (true) {
			// Listen for a TCP connection request.
			Socket connectionSocket = listenSocket.accept();
			
			// constructs an object to process the HTTP request message
			HttpRequest request = new HttpRequest(connectionSocket);
			
			//creates a new thread to process the request
			Thread thread = new Thread(request);
			// start the thread to handle the client request concurrently
			thread.start();
		}
	}
}

final class HttpRequest implements Runnable
{
	final static String CRLF = "\r\n";
	Socket socket;

	// Constructor
	public HttpRequest(Socket socket) throws Exception 
	{
		this.socket = socket;
	}

	// Implement the run() method of the Runnable interface.
	public void run()
	{
		try {
			processRequest(); //handles the actual HTTP request
		} catch (Exception e) {
			System.out.println(e); //will print any errors to the console
		}
	}

	private void processRequest() throws Exception
	{
		// Set up input and output streams for the socket
		InputStream is = socket.getInputStream();
		DataOutputStream os = new DataOutputStream(socket.getOutputStream());
		
		// set up input stream filters
		BufferedReader br = new BufferedReader(new InputStreamReader(is));
		
		// Reads the first line of the request
		String requestLine = br.readLine();
		System.out.println("");
		System.out.println(requestLine);
		
		// Read and print the remaining HTTP headers
		String headerLine = null;
		while((headerLine = br.readLine()).length()!= 0) {
			System.out.println(headerLine);
		}
		
		//Use tokenizer to break up the request line
		StringTokenizer tokens = new StringTokenizer(requestLine);
		tokens.nextToken(); // this will skip over the "GET"
		String fileName = tokens.nextToken(); 
		
		//Prepend a "." so that file request is within the current directory
		fileName = "." + fileName;
		
		//Open the requested file
		FileInputStream fis = null;
		boolean fileExists = true;
		
		try {
			fis = new FileInputStream(fileName);
		} catch (FileNotFoundException e) {
			fileExists = false;
		}
		
		
		String statusLine;
		String contentTypeLine; 
		String entityBody = null;
		
		if (fileExists) {
			// 200 OK if file is found
            statusLine = "HTTP/1.0 200 OK" + CRLF;
            contentTypeLine = "Content-type: " + contentType(fileName) + CRLF;
        } else {
        	// 404 not found if file is missing 
            statusLine = "HTTP/1.0 404 Not Found" + CRLF;
            contentTypeLine = "Content-type: text/html" + CRLF;
            entityBody = "<HTML><HEAD><TITLE>Not Found</TITLE></HEAD><BODY>Not Found</BODY></HTML>";
        }
		
		//Send the HTTP response to the browser
        os.writeBytes(statusLine); //sends status line 
        os.writeBytes(contentTypeLine); //send the content type
        os.writeBytes(CRLF); // send a blank line to indicate the end of the header lines
        
        //Send the actual file or error message
        if (fileExists) {
            sendBytes(fis, os);
            fis.close();
        } else {
            os.writeBytes(entityBody); //sends error
        }
        
        //closes the connection
        os.close();
        br.close();
        socket.close();
    }

	// will send file content to the output stream, 1KB at a time
    private static void sendBytes(FileInputStream fis, OutputStream os) throws Exception {
        //Construct a 1k buffer to hold bytes on their way to the socket.
    	byte[] buffer = new byte[1024];
        int bytes;
        
        //reads bytes from the file and sends them to the browser
        while ((bytes = fis.read(buffer)) != -1) {
            os.write(buffer, 0, bytes);
        }
    }

    // determines the content type based on file extension
    private static String contentType(String fileName) {
        if (fileName.endsWith(".htm") || fileName.endsWith(".html")) {
            return "text/html";
        } else if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) {
            return "image/jpeg";
        } else if (fileName.endsWith(".gif")) {
            return "image/gif";
        } else {
            return "application/octet-stream";
        }
    }	
	}
