package loader;

import device.Device;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class S19Loader {

    private enum SType {
        S0, S1, S9
    }

    private record ParseResult<T>(T value, String remaining) {}

    private record SRecord(SType type, int address, int[] data) {}

    public static int load(String filename, Device device) throws IOException {
        for (String line : Files.readAllLines(Path.of(filename))) {
            if (line.isBlank()) {
                continue;
            }

            SRecord record = parseLine(line.trim());

            if (record.type() == SType.S1) {
                for (int i = 0; i < record.data().length; i++) {
                    device.load(record.address() + i, record.data()[i]);
                }
            }

            if (record.type() == SType.S9) {
                return record.address();
            }
        }

        throw new IllegalArgumentException("missing S9 entry point");
    }

    private static ParseResult<SType> parseType(String input) {
        if (input.length() < 2 || input.charAt(0) != 'S') {
            throw new IllegalArgumentException("Invalid S record");
        }

        SType type = switch (input.charAt(1)) {
            case '0' -> SType.S0;
            case '1' -> SType.S1;
            case '9' -> SType.S9;
            default -> throw new IllegalArgumentException(
                "Unsupported S record type"
            );
        };

        return new ParseResult<>(type, input.substring(2));
    }

    private static ParseResult<Integer> parseByte(String input) {
        if (input.length() < 2) {
            throw new IllegalArgumentException("expected a byte");
        }

        int value = Integer.parseInt(input.substring(0, 2), 16);

        return new ParseResult<>(value, input.substring(2));
    }

    private static ParseResult<Integer> parseWord(String input) {
        if (input.length() < 4) {
            throw new IllegalArgumentException("expected a word");
        }

        int value = Integer.parseInt(input.substring(0, 4), 16);

        return new ParseResult<>(value, input.substring(4));
    }

    private static SRecord parseLine(String input) {
        var typeResult = parseType(input);
        var countResult = parseByte(typeResult.remaining());
        var addressResult = parseWord(countResult.remaining());

        SType type = typeResult.value();
        int count = countResult.value();
        int address = addressResult.value();

        if (count < 3) {
            throw new IllegalArgumentException("invalid S record byte count");
        }

        int dataLength = count - 3;
        int[] data = new int[dataLength];

        String remaining = addressResult.remaining();

        int sum = count;
        sum += (address >> 8) & 0xFF;
        sum += address & 0xFF;

        for (int i = 0; i < dataLength; i++) {
            var result = parseByte(remaining);

            data[i] = result.value();
            remaining = result.remaining();

            sum += data[i];
        }

        var checksumResult = parseByte(remaining);
        int checksum = checksumResult.value();

        sum += checksum;

        if ((sum & 0xFF) != 0xFF) {
            throw new IllegalArgumentException("invalid S record checksum");
        }

        if (!checksumResult.remaining().isEmpty()) {
            throw new IllegalArgumentException("unexpected data after checksum");
        }

        return new SRecord(type, address, data);
    }
}
