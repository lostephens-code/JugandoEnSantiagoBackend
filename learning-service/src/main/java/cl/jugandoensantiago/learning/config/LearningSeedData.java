package cl.jugandoensantiago.learning.config;

import java.util.List;
import cl.jugandoensantiago.learning.domain.Capsule;
import cl.jugandoensantiago.learning.domain.CapsuleRepository;
import cl.jugandoensantiago.learning.domain.Topic;
import cl.jugandoensantiago.learning.domain.TopicRepository;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Carga los temas y cápsulas iniciales una sola vez en la base local. */
@Configuration
public class LearningSeedData {
    private static final List<Topic> TOPICS = List.of(
            new Topic("ia-fundamentos", "Fundamentos de IA", "Conceptos básicos de inteligencia artificial."),
            new Topic("ia-cotidiana", "IA en la vida diaria", "Ejemplos de IA que usamos cada día."),
            new Topic("robotica", "Robótica e IA", "Cómo se combinan robots y sistemas inteligentes."),
            new Topic("ia-medioambiente", "IA y medio ambiente", "IA para observar y proteger la naturaleza."),
            new Topic("futuro-ia", "El futuro de la IA", "Oportunidades y preguntas para el futuro."),
            new Topic("datos", "Datos y aprendizaje automático", "Cómo se usan datos para entrenar modelos."),
            new Topic("vision", "Visión por computador", "Cómo una máquina analiza imágenes."),
            new Topic("voz", "Voz e inteligencia artificial", "Reconocimiento y generación de voz."),
            new Topic("etica", "Ética de la IA", "Decisiones responsables al crear IA."),
            new Topic("privacidad", "Privacidad y seguridad", "Cuidado de datos en sistemas inteligentes."),
            new Topic("creatividad", "IA y creatividad", "Usos creativos de modelos generativos."),
            new Topic("salud", "IA y salud", "Aplicaciones que apoyan la salud."),
            new Topic("transporte", "IA y transporte", "Rutas, movilidad y seguridad."),
            new Topic("historia", "Historia de la computación", "Hitos que dieron origen a la IA."),
            new Topic("modelos", "Modelos generativos", "Cómo generan texto e imágenes los modelos."));

    private static final List<Capsule> CAPSULES = List.of(
            capsule("plaza-armas", "ia-fundamentos", "Introducción a la Inteligencia Artificial",
                    "Una cápsula breve para reconocer cómo aprende una máquina.",
                    "https://www.youtube.com/results?search_query=introduccion+a+la+inteligencia+artificial"),
            capsule("santa-lucia", "ia-cotidiana", "IA en la vida diaria",
                    "Descubre ejemplos cotidianos de inteligencia artificial.",
                    "https://www.youtube.com/results?search_query=inteligencia+artificial+vida+diaria"),
            capsule("parque-forestal", "robotica", "Robótica e IA",
                    "Conoce cómo un robot usa sensores y modelos.",
                    "https://www.youtube.com/results?search_query=robotica+inteligencia+artificial"),
            capsule("la-moneda", "ia-medioambiente", "IA y el medio ambiente",
                    "Explora usos de IA para estudiar el entorno.",
                    "https://www.youtube.com/results?search_query=inteligencia+artificial+medio+ambiente"),
            capsule("museo-bellas-artes", "futuro-ia", "El futuro de la IA",
                    "Preguntas para imaginar cómo seguiremos usando IA.",
                    "https://www.youtube.com/results?search_query=futuro+de+la+inteligencia+artificial"),
            capsule("gam", "ia-fundamentos", "Fundamentos de IA",
                    "Aprende las ideas esenciales detrás de la IA.",
                    "https://www.youtube.com/results?search_query=fundamentos+de+ia"));

    private static Capsule capsule(String location, String topic, String title, String description, String url) {
        return new Capsule(location, topic, title, "Equipo Aprendo IA", description, url, true, true);
    }

    @Bean
    ApplicationRunner seedLearningData(TopicRepository topics, CapsuleRepository capsules) {
        return args -> {
            for (Topic topic : TOPICS) {
                if (!topics.existsById(topic.getId())) {
                    topics.save(topic);
                }
            }
            if (capsules.count() == 0) {
                capsules.saveAll(CAPSULES);
            }
        };
    }
}