package tn.esprit.cvservice;

import org.junit.jupiter.api.Test;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Mode dev (SECURITY_ENABLED=false) : aucun token, le studentId vient du corps (utilisé par le front « demo »). */
@SpringBootTest(properties = {"studhire.security.enabled=false", "spring.datasource.url=jdbc:h2:mem:cvdev;DB_CLOSE_DELAY=-1"})
class CvDevModeTest {

    @Autowired WebApplicationContext context;
    @MockitoBean RabbitTemplate rabbitTemplate;

    @Test
    void sansToken_leStudentIdDuCorpsEstUtilise() throws Exception {
        MockMvc mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        mvc.perform(post("/api/cvs").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"studentId\":\"4\",\"title\":\"CV démo\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.studentId").value("4"));
        mvc.perform(get("/api/cvs/student/4")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(post("/api/cvs").contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"CV\"}"))
                .andExpect(status().isBadRequest());
    }
}
