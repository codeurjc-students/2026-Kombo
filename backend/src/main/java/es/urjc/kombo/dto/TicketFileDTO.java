package es.urjc.kombo.dto;

// The PDF ticket of an order: its file name (ticket-<order number>.pdf) and its content
public record TicketFileDTO(String fileName, byte[] content) {
}
