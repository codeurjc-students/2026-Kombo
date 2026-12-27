package es.urjc.kombo.dto;

import java.util.Arrays;
import java.util.Objects;

// The PDF ticket of an order: its file name (ticket-<order number>.pdf) and its content. A record compares
// an array by reference, so equals and hashCode are overridden to compare the bytes; toString shows only their number.
public record TicketFileDTO(String fileName, byte[] content) {

    @Override
    public boolean equals(Object other) {
        return other instanceof TicketFileDTO ticket
                && Objects.equals(fileName, ticket.fileName)
                && Arrays.equals(content, ticket.content);
    }

    @Override
    public int hashCode() {
        return 31 * Objects.hashCode(fileName) + Arrays.hashCode(content);
    }

    @Override
    public String toString() {
        return "TicketFileDTO[fileName=" + fileName + ", content=" + content.length + " bytes]";
    }
}
