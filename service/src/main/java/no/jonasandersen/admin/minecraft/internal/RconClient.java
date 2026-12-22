package no.jonasandersen.admin.minecraft.internal;

import java.io.Closeable;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

public class RconClient implements Closeable {

  private static final int CONNECT_TIMEOUT_MS = 5000;
  private static final int DEFAULT_MAX_PACKET_LENGTH = 1024 * 1024;
  private static final int DEFAULT_READ_TIMEOUT_MS = 500;
  private static final int MIN_PACKET_LENGTH = 10;
  private static final int TYPE_RESPONSE = 0;
  private static final int TYPE_COMMAND = 2;
  private static final int TYPE_AUTH = 3;

  private final Socket socket;
  private final DataInputStream in;
  private final OutputStream out;
  private final int maxPacketLength;
  private int nextId = 1;

  public RconClient(String host, int port, String password) throws IOException {
    this(host, port, password, DEFAULT_READ_TIMEOUT_MS);
  }

  public RconClient(String host, int port, String password, int readTimeoutMs)
      throws IOException {
    this(host, port, password, readTimeoutMs, DEFAULT_MAX_PACKET_LENGTH);
  }

  public RconClient(String host, int port, String password, int readTimeoutMs, int maxPacketLength)
      throws IOException {
    if (readTimeoutMs <= 0) {
      throw new IllegalArgumentException("Read timeout must be positive");
    }
    if (maxPacketLength < MIN_PACKET_LENGTH || maxPacketLength > Integer.MAX_VALUE - 4) {
      throw new IllegalArgumentException("Invalid maximum RCON packet length: " + maxPacketLength);
    }

    this.maxPacketLength = maxPacketLength;
    socket = new Socket();
    try {
      socket.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
      socket.setSoTimeout(readTimeoutMs);
      in = new DataInputStream(socket.getInputStream());
      out = socket.getOutputStream();

      int authId = nextRequestId();
      writePacket(authId, TYPE_AUTH, password);

      boolean preliminaryResponseSeen = false;
      while (true) {
        Packet packet = readPacket();
        if (packet.id() == -1) {
          throw new IOException("RCON auth failed");
        }
        if (packet.id() != authId) {
          throw new IOException("Unexpected RCON authentication response ID: " + packet.id());
        }
        if (packet.type() == TYPE_COMMAND) {
          break;
        }
        if (packet.type() == TYPE_RESPONSE && !preliminaryResponseSeen) {
          preliminaryResponseSeen = true;
          continue;
        }
        throw new IOException("Unexpected RCON authentication response type: " + packet.type());
      }
    } catch (IOException | RuntimeException e) {
      try {
        socket.close();
      } catch (IOException closeFailure) {
        e.addSuppressed(closeFailure);
      }
      throw e;
    }
  }

  public synchronized String command(String cmd) throws IOException {
    int commandId = nextRequestId();
    int sentinelId = nextRequestId();
    try {
      writePacket(commandId, TYPE_COMMAND, cmd);

      ByteArrayOutputStream response = new ByteArrayOutputStream();
      boolean sentinelSent = false;
      while (true) {
        Packet packet = readPacket();
        if (packet.id() == commandId && packet.type() == TYPE_RESPONSE) {
          byte[] body = packet.body();
          response.write(body, 0, body.length);
          if (!sentinelSent) {
            writePacket(sentinelId, TYPE_COMMAND, "");
            sentinelSent = true;
          }
          continue;
        }
        if (sentinelSent && packet.id() == sentinelId && packet.type() == TYPE_RESPONSE) {
          return response.toString(StandardCharsets.UTF_8);
        }
        throw new IOException(
            "Unexpected RCON command response packet (id " + packet.id() + ", type "
                + packet.type() + ")");
      }
    } catch (IOException e) {
      try {
        socket.close();
      } catch (IOException closeFailure) {
        e.addSuppressed(closeFailure);
      }
      throw e;
    }
  }

  private void writePacket(int id, int type, String body) throws IOException {
    byte[] payload = body.getBytes(StandardCharsets.UTF_8);
    if (payload.length > maxPacketLength - MIN_PACKET_LENGTH) {
      throw new IOException("RCON packet exceeds maximum length: " + maxPacketLength);
    }
    int length = MIN_PACKET_LENGTH + payload.length;

    ByteBuffer buf = ByteBuffer.allocate(4 + length).order(ByteOrder.LITTLE_ENDIAN);
    buf.putInt(length)
        .putInt(id)
        .putInt(type)
        .put(payload)
        .put((byte) 0)
        .put((byte) 0);

    out.write(buf.array());
    out.flush();
  }

  private Packet readPacket() throws IOException {
    int respLen = Integer.reverseBytes(in.readInt());
    if (respLen < MIN_PACKET_LENGTH || respLen > maxPacketLength) {
      throw new IOException("Invalid RCON packet length: " + respLen);
    }

    byte[] data = in.readNBytes(respLen);
    if (data.length < respLen) {
      throw new EOFException("Truncated RCON packet");
    }

    ByteBuffer r = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
    int id = r.getInt();
    int type = r.getInt();
    byte[] text = new byte[respLen - 10];
    r.get(text);
    if (r.get() != 0 || r.get() != 0) {
      throw new IOException("Invalid RCON packet terminator");
    }

    return new Packet(id, type, text);
  }

  private int nextRequestId() {
    int id = nextId++;
    if (id == -1) {
      id = nextId++;
    }
    return id;
  }

  @Override
  public void close() throws IOException {
    socket.close();
  }

  private record Packet(int id, int type, byte[] body) {

  }
}