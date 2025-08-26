package org.managers;

import org.unrealfff.commands.Container;
import org.unrealfff.utility.Response;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.nio.ByteBuffer;
import java.nio.channels.*;
import java.util.HashSet;


/**
 * Класс для обмена данными с клиентом
 */
public class NetworkManager {
    Selector selector;
    ServerSocketChannel serverSocket;
    HashSet<SocketChannel> clients;
    Router router;


    public boolean init(Router router) {
        try {
            selector = Selector.open();
            serverSocket = ServerSocketChannel.open();
            serverSocket.bind(new InetSocketAddress(5454));
            serverSocket.configureBlocking(false);
            serverSocket.register(selector, SelectionKey.OP_ACCEPT);
            clients = new HashSet<>();
            this.router = router;

            return true;
        }
        catch (IOException e) {
            return false;
        }
    }
    public Selector getSelector() {
        return this.selector;
    }

    public void run() {
        try {
        while (true) {
                if(selector.select() == 0) continue;
                for (var key : selector.selectedKeys()) {
                    if (key.isAcceptable()) {
                        if(key.channel() instanceof ServerSocketChannel channel) {
                            var client = channel.accept();
                            var socket = client.socket();
                            client.configureBlocking(false);
                            client.register(selector, SelectionKey.OP_READ);
                            clients.add(client);
                        }
                        else {
                            throw new RuntimeException("unknown channel");
                        }
                    }
                    else if(key.isReadable()) {
                        if(key.channel() instanceof SocketChannel client) {
                            ByteBuffer inBuffer = ByteBuffer.allocate(1024*8);
                            //ByteBuffer outBuffer = ByteBuffer.allocate(1024);
                            int bytesRead;
                            try {
                                bytesRead = client.read(inBuffer);
                            }
                            catch (ClosedChannelException | SocketException e) {
                                clients.remove(client);
                                selector.selectedKeys().clear();
                                System.out.println("client disconnected");
                                client.close();
                                continue;
                            }
                            if (bytesRead == -1) {
                                client.close();
                                clients.remove(client);
                            }
                            inBuffer.flip();
                            //var data = new String(byteBuffer.array(), byteBuffer.position(), bytesRead);
                            var data = deserialize(inBuffer.array());
                            Response response = router.run(data);
                            //System.out.println(data);
                            inBuffer.clear();
                            ByteBuffer outBuffer = ByteBuffer.wrap(serializer(response));
                            //outBuffer.flip();
                            try {
                                while (outBuffer.hasRemaining()) {
                                    client.write(outBuffer);
                                }
                            }
                            catch (ClosedChannelException e) {
                                clients.remove(client);
                                client.close();
                                selector.selectedKeys().clear();
                                System.out.println("client disconnected");
                                continue;
                            }
                            outBuffer.clear();

                        }
                        else {
                            throw new RuntimeException("unknown channel");
                        }
                    }
                }
                selector.selectedKeys().clear();
            }

        }
        catch(IOException e) {
            throw new RuntimeException(e);
        }
        finally {
            for (var client : clients) {
                try{
                    client.close();
                }
                catch (IOException e) {
                    System.out.println(e);
                }
            }
        }
    }

    /**
     * Метод для сериализации данных
     * @param obj Объект
     * @return сериализованные данные
     */
    public static byte[] serializer(Object obj) {
        if (obj == null) return null;
        try (ByteArrayOutputStream bos = new ByteArrayOutputStream();
             ObjectOutputStream oos = new ObjectOutputStream(bos)) {
            oos.writeObject(obj);
            return bos.toByteArray();
        } catch (IOException e) {
            System.err.println("Serialization failed: " + e.getMessage());
            return null;
        }
    }

    /**
     * Метод для сериализации полученных данных
     * @param bytes данные
     * @return десериализованный объект
     */
    public static Container deserialize(byte[] bytes) {
        if (bytes == null) return null;
        try (ObjectInputStream ois = new ObjectInputStream(new ByteArrayInputStream(bytes))) {
            return (Container) ois.readObject();
        } catch (IOException | ClassNotFoundException e) {
            System.err.println("Deserialization failed: " + e.getMessage());
            return null;
        }
    }
}