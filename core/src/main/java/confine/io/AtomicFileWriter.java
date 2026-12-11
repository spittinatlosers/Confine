package confine.io;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.Charset;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFileAttributeView;
import java.nio.file.attribute.PosixFileAttributes;
import java.nio.file.attribute.PosixFilePermissions;

public final class AtomicFileWriter {

    public void write(Path path, String content, Charset charset) {
        if (path == null) {
            throw new NullPointerException("path");
        }
        if (content == null) {
            throw new NullPointerException("content");
        }
        if (charset == null) {
            throw new NullPointerException("charset");
        }
        Path parent = path.getParent();
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }
            PosixFileAttributeView source = Files.getFileAttributeView(path, PosixFileAttributeView.class);
            PosixFileAttributes attributes = null;
            if (source != null) {
                try {
                    attributes = source.readAttributes();
                } catch (NoSuchFileException ignored) {
                }
            }
            Path directory = path.toAbsolutePath().getParent();
            Path temp;
            if (source == null) {
                temp = Files.createTempFile(directory, ".confine-", ".tmp");
            } else {
                String initialMode = attributes == null ? "rw-rw-rw-" : "rw-------";
                temp = Files.createTempFile(directory, ".confine-", ".tmp",
                        PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString(initialMode)));
            }
            try {
                try (FileChannel channel = FileChannel.open(
                        temp,
                        StandardOpenOption.WRITE)) {
                    ByteBuffer buffer = ByteBuffer.wrap(content.getBytes(charset));
                    while (buffer.hasRemaining()) {
                        channel.write(buffer);
                    }
                    if (attributes != null) {
                        PosixFileAttributeView view = Files.getFileAttributeView(temp, PosixFileAttributeView.class);
                        PosixFileAttributes current = view.readAttributes();
                        if (!current.group().equals(attributes.group())) {
                            view.setGroup(attributes.group());
                        }
                        if (!current.owner().equals(attributes.owner())) {
                            view.setOwner(attributes.owner());
                        }
                        view.setPermissions(attributes.permissions());
                    }
                    channel.force(true);
                }
                try {
                    Files.move(
                            temp,
                            path,
                            StandardCopyOption.REPLACE_EXISTING,
                            StandardCopyOption.ATOMIC_MOVE);
                } catch (AtomicMoveNotSupportedException exception) {
                    Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
                }
            } catch (IOException exception) {
                try {
                    Files.deleteIfExists(temp);
                } catch (IOException suppressed) {
                    exception.addSuppressed(suppressed);
                }
                throw exception;
            }
        } catch (IOException exception) {
            throw new IllegalStateException("failed to write " + path, exception);
        }
    }
}
