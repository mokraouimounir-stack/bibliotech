package com.bibliotech.security;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import javax.security.auth.login.Configuration;
import java.net.URL;
import java.nio.file.Paths;
import java.util.logging.Logger;

/**
 * Charge la configuration JAAS (jaas.conf) au démarrage de l'application.
 * Preuve demandée par le sujet : une ligne "JAAS : configuration chargée" dans les logs de Tomcat.
 */
@WebListener
public class JaasInitializer implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(JaasInitializer.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        String chemin = sce.getServletContext().getRealPath("/WEB-INF/classes/jaas.conf");
        if (chemin == null) {                     // WAR non décompressé : on passe par le classpath
            try {
                URL url = JaasInitializer.class.getClassLoader().getResource("jaas.conf");
                chemin = Paths.get(url.toURI()).toString();
            } catch (Exception e) {
                throw new IllegalStateException("jaas.conf introuvable", e);
            }
        }

        System.setProperty("java.security.auth.login.config", chemin);
        Configuration.getConfiguration().refresh();          // (re)lit le fichier

        boolean ok = Configuration.getConfiguration().getAppConfigurationEntry("BiblioTechLogin") != null
                  && Configuration.getConfiguration().getAppConfigurationEntry("BiblioTechToken") != null;
        if (!ok) {
            throw new IllegalStateException("jaas.conf chargé mais entrées BiblioTechLogin/BiblioTechToken absentes");
        }
        LOG.info("JAAS : configuration chargée (BiblioTechLogin, BiblioTechToken) depuis " + chemin);
    }
}