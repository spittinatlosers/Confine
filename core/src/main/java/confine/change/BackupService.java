package confine.change;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.FileAlreadyExistsException;

public final class BackupService {

    public Path backup(Path source, int version) {
        if (source == null) {
            throw new NullPointerException("source");
        }
        if (!Files.exists(source)) {
            return null;
        }
        String fileName = source.getFileName().toString();
        int dot = fileName.lastIndexOf('.');
        String stem = (dot > 0 ? fileName.substring(0, dot) : fileName) + "-backup-v" + version;
        String extension = dot > 0 ? fileName.substring(dot) : "";
        try {
            for (int attempt = 0; ; attempt++) {
                String suffix = attempt == 0 ? "" : "-" + attempt;
                Path target = source.resolveSibling(stem + suffix + extension);
                try {
                    return Files.copy(source, target);
                } catch (FileAlreadyExistsException occupied) {
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("failed to backup " + source, exception);
        }
    }
}
