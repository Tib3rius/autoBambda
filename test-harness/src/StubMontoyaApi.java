import burp.api.montoya.*;
import burp.api.montoya.ai.Ai;
import burp.api.montoya.bambda.Bambda;
import burp.api.montoya.burpsuite.BurpSuite;
import burp.api.montoya.collaborator.Collaborator;
import burp.api.montoya.comparer.Comparer;
import burp.api.montoya.decoder.Decoder;
import burp.api.montoya.extension.Extension;
import burp.api.montoya.http.Http;
import burp.api.montoya.intruder.Intruder;
import burp.api.montoya.logging.Logging;
import burp.api.montoya.organizer.Organizer;
import burp.api.montoya.persistence.Persistence;
import burp.api.montoya.project.Project;
import burp.api.montoya.proxy.Proxy;
import burp.api.montoya.repeater.Repeater;
import burp.api.montoya.scanner.Scanner;
import burp.api.montoya.scope.Scope;
import burp.api.montoya.sitemap.SiteMap;
import burp.api.montoya.ui.UserInterface;
import burp.api.montoya.utilities.Utilities;
import burp.api.montoya.websocket.WebSockets;

/**
 * Stub MontoyaApi that provides utilities (randomUtils, etc.) for testing.
 */
public class StubMontoyaApi implements MontoyaApi {

    private final StubUtilities utilities = new StubUtilities();
    private final StubCollaborator collaborator = new StubCollaborator();
    private final StubSiteMap siteMap = new StubSiteMap();

    @Override public Utilities utilities() { return utilities; }
    @Override public Collaborator collaborator() { return collaborator; }

    /** Get the underlying collaborator for test harness interaction injection */
    public StubCollaborator getCollaborator() { return collaborator; }

    // Everything else throws - these aren't used in typical Bambda scan checks
    @Override public Ai ai() { throw new UnsupportedOperationException("ai() not available in test harness"); }
    @Override public Bambda bambda() { throw new UnsupportedOperationException("bambda() not available in test harness"); }
    @Override public BurpSuite burpSuite() { throw new UnsupportedOperationException("burpSuite() not available in test harness"); }
    @Override public Comparer comparer() { throw new UnsupportedOperationException("comparer() not available in test harness"); }
    @Override public Decoder decoder() { throw new UnsupportedOperationException("decoder() not available in test harness"); }
    @Override public Extension extension() { throw new UnsupportedOperationException("extension() not available in test harness"); }
    @Override public Http http() { throw new UnsupportedOperationException("http() not available in test harness - use the 'http' parameter in active checks"); }
    @Override public Intruder intruder() { throw new UnsupportedOperationException("intruder() not available in test harness"); }
    @Override public Logging logging() { throw new UnsupportedOperationException("logging() not available in test harness"); }
    @Override public Organizer organizer() { throw new UnsupportedOperationException("organizer() not available in test harness"); }
    @Override public Persistence persistence() { throw new UnsupportedOperationException("persistence() not available in test harness"); }
    @Override public Project project() { throw new UnsupportedOperationException("project() not available in test harness"); }
    @Override public Proxy proxy() { throw new UnsupportedOperationException("proxy() not available in test harness"); }
    @Override public Repeater repeater() { throw new UnsupportedOperationException("repeater() not available in test harness"); }
    @Override public Scanner scanner() { throw new UnsupportedOperationException("scanner() not available in test harness"); }
    @Override public Scope scope() { throw new UnsupportedOperationException("scope() not available in test harness"); }
    @Override public SiteMap siteMap() { return siteMap; }

    /** Get the underlying siteMap for test harness issue pre-population */
    public StubSiteMap getSiteMap() { return siteMap; }
    @Override public UserInterface userInterface() { throw new UnsupportedOperationException("userInterface() not available in test harness"); }
    @Override public WebSockets websockets() { throw new UnsupportedOperationException("websockets() not available in test harness"); }
}
