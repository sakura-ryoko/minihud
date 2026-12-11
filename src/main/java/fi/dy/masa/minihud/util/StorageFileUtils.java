package fi.dy.masa.minihud.util;

import java.nio.file.Files;
import java.nio.file.Path;
import javax.annotation.Nullable;
import org.apache.logging.log4j.Logger;

import fi.dy.masa.minihud.Reference;

/**
 * Helpers for resolving and migrating the per-server/per-dimension storage files.
 *
 * <p>These methods are free of any Minecraft state, so that the path handling can be
 * tested against a real file system. The crash that this fixes was caused by
 * {@link Path#resolve(String)} throwing an {@link java.nio.file.InvalidPathException}
 * for a server address that contained a {@code '?'} (which is illegal in file names on
 * Windows), which then killed the client thread.</p>
 */
public class StorageFileUtils
{
    /**
     * Resolves the given file name inside the given directory.
     *
     * @param saveDir the storage directory
     * @param fileName the file name
     * @return the resolved path if it is a direct child of {@code saveDir}, otherwise
     *         null (ie. if the name is invalid on this platform, empty, or would
     *         resolve outside of the directory)
     */
    @Nullable
    public static Path resolveStorageFile(Path saveDir, @Nullable String fileName)
    {
        try
        {
            if (fileName != null && fileName.isBlank() == false)
            {
                Path file = saveDir.resolve(fileName).normalize().toAbsolutePath();
                Path dir = saveDir.toAbsolutePath();

                // The file must be a direct child of the storage directory, it must not be
                // able to escape it via "..", an absolute path or a sub directory.
                if (dir.equals(file.getParent()))
                {
                    return file;
                }
            }
        }
        catch (Exception e)
        {
            // For example InvalidPathException, for a character that is illegal
            // in file names on the current platform ("?" on Windows for example).
            return null;
        }

        return null;
    }

    /**
     * @return the name to use if even the sanitized name could not be resolved into a valid path
     */
    public static String getFallbackFileName()
    {
        return Reference.MOD_ID + "_default.json";
    }

    /**
     * Moves a data file that was stored under the old (un-sanitized) name over to the new,
     * sanitized name, so that the existing per-server/per-dimension data (seeds, structures,
     * shapes etc.) is not lost because of the sanitizing change.
     *
     * @return true if a file was migrated
     */
    public static boolean migrateLegacyFile(Path saveDir, Path newFile, @Nullable String legacyName, Logger logger)
    {
        if (legacyName == null || legacyName.isBlank() || legacyName.equals(newFile.getFileName().toString()))
        {
            return false;
        }

        try
        {
            Path legacyFile = resolveStorageFile(saveDir, legacyName);

            // Note: on Windows the legacy name may contain characters that are illegal in
            // file names, in which case resolveStorageFile() returns null and there is
            // simply nothing to migrate (such a file could never have been created there).
            if (legacyFile != null && Files.isRegularFile(legacyFile) && Files.exists(newFile) == false)
            {
                Files.move(legacyFile, newFile);
                logger.info("migrateLegacyFile(): Migrated the legacy storage file '{}' -> '{}'",
                            legacyFile.getFileName(), newFile.getFileName());
                return true;
            }
        }
        catch (Exception e)
        {
            logger.warn("migrateLegacyFile(): Failed to migrate the legacy storage file '{}'; {}", legacyName, e.toString());
        }

        return false;
    }
}
