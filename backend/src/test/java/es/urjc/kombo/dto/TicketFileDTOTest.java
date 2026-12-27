package es.urjc.kombo.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

// Two tickets are equal when their file name and their bytes are equal, although the arrays are different objects
class TicketFileDTOTest {

    private final TicketFileDTO ticket = new TicketFileDTO("ticket-1010.pdf", new byte[] { 1, 2, 3 });

    @Test
    void ticketsWithTheSameNameAndContentAreEqual() {
        TicketFileDTO same = new TicketFileDTO("ticket-1010.pdf", new byte[] { 1, 2, 3 });

        assertThat(ticket).isEqualTo(same).hasSameHashCodeAs(same);
    }

    @Test
    void ticketsWithAnotherNameOrContentAreDifferent() {
        assertThat(ticket)
                .isNotEqualTo(new TicketFileDTO("ticket-1011.pdf", new byte[] { 1, 2, 3 }))
                .isNotEqualTo(new TicketFileDTO("ticket-1010.pdf", new byte[] { 1, 2, 4 }))
                .isNotEqualTo(null);
    }

    @Test
    void theTextShowsTheSizeOfTheContentAndNotItsBytes() {
        assertThat(ticket).hasToString("TicketFileDTO[fileName=ticket-1010.pdf, content=3 bytes]");
    }
}
