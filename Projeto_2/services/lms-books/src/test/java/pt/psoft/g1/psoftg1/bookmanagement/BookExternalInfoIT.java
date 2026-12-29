package pt.psoft.g1.psoftg1.bookmanagement;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import pt.psoft.g1.psoftg1.authormanagement.model.Author;
import pt.psoft.g1.psoftg1.authormanagement.repositories.AuthorRepository;
import pt.psoft.g1.psoftg1.bookmanagement.repositories.BookRepository;
import pt.psoft.g1.psoftg1.bookmanagement.services.BookDetailsDTO;
import pt.psoft.g1.psoftg1.bookmanagement.services.BookInfoProvider;
import pt.psoft.g1.psoftg1.genremanagement.model.Genre;
import pt.psoft.g1.psoftg1.genremanagement.repositories.GenreRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Opaque-box test of the bibliographic sources over HTTP, ported from P1 (BookExternalInfoIT and
 * BookControllerIntegrationTest): controller, security, service, repositories and only the provider port replaced.
 */
@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_CLASS)
class BookExternalInfoIT {

    private static final String ISBN = "9780201633610";

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private GenreRepository genreRepository;
    @Autowired
    private AuthorRepository authorRepository;
    @Autowired
    private BookRepository bookRepository;
    @MockBean
    private BookInfoProvider bookInfoProvider;

    @Test
    void aBookIsConsultedInTheSourcesAndThenCreatedWithTheDataTheyGive() throws Exception {
        Author author = authorRepository.save(new Author("Erich Gamma", "Author Bio", null));
        genreRepository.save(new Genre("Software E2E"));
        given(bookInfoProvider.findBookByIsbn(ISBN)).willReturn(Optional.of(new BookDetailsDTO(ISBN,
                "Design Patterns", "Elements of Reusable Object-Oriented Software", List.of("Erich Gamma"),
                "Software E2E", "Addison-Wesley", "1994", null, "googlebooks+openlibrary")));

        mockMvc.perform(get("/api/books/external/" + ISBN).with(as("ROLE_LIBRARIAN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isbn").value(ISBN))
                .andExpect(jsonPath("$.title").value("Design Patterns"))
                .andExpect(jsonPath("$.authors[0]").value("Erich Gamma"))
                .andExpect(jsonPath("$.genre").value("Software E2E"))
                .andExpect(jsonPath("$.publisher").value("Addison-Wesley"))
                .andExpect(jsonPath("$.sourceProvider").value("googlebooks+openlibrary"));

        mockMvc.perform(put("/api/books/" + ISBN).with(as("ROLE_LIBRARIAN"))
                        .param("authors", String.valueOf(author.getAuthorNumber())))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(header().string("ETag", "\"0\""))
                .andExpect(jsonPath("$.title").value("Design Patterns"))
                .andExpect(jsonPath("$.description").value("Elements of Reusable Object-Oriented Software"))
                .andExpect(jsonPath("$.genre").value("Software E2E"));
        assertEquals("Design Patterns", bookRepository.findByIsbn(ISBN).orElseThrow().getTitle().toString());
    }

    @Test
    void readersCanConsultTheSourcesAndAnUnknownIsbnIsNotFound() throws Exception {
        given(bookInfoProvider.findBookByIsbn(any())).willReturn(Optional.empty());
        mockMvc.perform(get("/api/books/external/9780000000999").with(as("ROLE_READER")))
                .andExpect(status().isNotFound());
    }

    @Test
    void theSourcesAreNotCalledWithoutPermission() throws Exception {
        mockMvc.perform(get("/api/books/external/" + ISBN)).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/books/9782826012092").contentType(MediaType.MULTIPART_FORM_DATA))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/books/9782826012092").with(as("ROLE_READER"))
                .contentType(MediaType.MULTIPART_FORM_DATA)).andExpect(status().isForbidden());
        verifyNoInteractions(bookInfoProvider);
        assertTrue(bookRepository.findByIsbn("9782826012092").isEmpty());
    }

    private static RequestPostProcessor as(String role) {
        return jwt().authorities(new SimpleGrantedAuthority(role));
    }
}
