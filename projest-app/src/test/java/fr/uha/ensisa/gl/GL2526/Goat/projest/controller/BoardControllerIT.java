package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.junit.jupiter.api.*;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions; // Ajout
import org.openqa.selenium.support.ui.WebDriverWait; // Ajout

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.util.List;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class BoardControllerIT {

    private WebDriver driver;
    private String host;
    private String port;

    @BeforeAll
    public void setupWebDriver() throws java.net.MalformedURLException {
        host = System.getProperty("host", "localhost");
        port = System.getProperty("servlet.port", "9091");


        String remoteProperty = System.getProperty("selenium.remote.browser");

        System.out.println("DEBUG: selenium.remote.browser = " + remoteProperty);

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*");
        options.addArguments("--headless"); // Exécuter en mode headless
        options.addArguments("--no-sandbox"); // Bonnes pratiques pour l'IT
        options.addArguments("--disable-dev-shm-usage"); // Bonnes pratiques pour l'IT

        if (remoteProperty != null && "true".equalsIgnoreCase(remoteProperty)) {
            System.out.println("DEBUG: Running in REMOTE mode (GitLab)");
            driver = new org.openqa.selenium.remote.RemoteWebDriver(
                    new java.net.URL("http://selenium:4444"),
                    options
            );
        } else {
            System.out.println("DEBUG: Running in LOCAL mode");
            io.github.bonigarcia.wdm.WebDriverManager.chromedriver().setup();
            driver = new org.openqa.selenium.chrome.ChromeDriver(options);
        }

        // Attente implicite de 10 secondes pour tous les findElement
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
    }

    @AfterAll
    public void shutdownWebDriver() {
        if (driver != null) {
            driver.quit();
        }
    }

    private String getBaseUrl() {
        return "http://" + host + ":" + port;
    }

    @Test
    @DisplayName("IT_Board: Affichage de la page de liste des Boards")
    public void testListBoardsPage() {
        driver.get(getBaseUrl() + "/boards");
        String pageSource = driver.getPageSource();
        // Vérifie la présence du titre principal "Boards" (ou boards en minuscule)
        assertTrue(pageSource.contains("Boards") || pageSource.contains("boards"),
                "La page /boards ne contient pas le mot 'Boards'");
    }

    @Test
    @DisplayName("IT_Board: La création de Board doit fonctionner et être visible dans la liste")
    public void testCreateBoard() {
        driver.get(getBaseUrl() + "/boards");

        // --- Correction: Utilisation d'un nom de Board unique ---
        String boardName = "Test Board IT " + System.currentTimeMillis();

        // 1. Soumettre le formulaire
        WebElement nameInput = driver.findElement(By.name("name"));
        WebElement descriptionInput = driver.findElement(By.name("description"));
        WebElement submitButton = driver.findElement(By.cssSelector("button[type='submit']"));

        nameInput.sendKeys(boardName);
        descriptionInput.sendKeys("Description IT");
        submitButton.click();

        // 2. Vérification: S'assurer que le Board est visible sur la page /boards (où la redirection nous mène)

        // XPath ciblant un élément 'a' de classe 'board-card' qui contient un élément avec le nom du Board.
        By boardCardLocator = By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + boardName + "')]]");

        // Utilisation de WebDriverWait pour attendre spécifiquement l'élément créé (plus fiable que l'attente implicite)
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        WebElement boardElement = wait.until(
                ExpectedConditions.presenceOfElementLocated(boardCardLocator)
        );

        // Assertion finale
        Assertions.assertNotNull(boardElement,
                "Le board créé n'a pas été trouvé sur /boards. Nom cherché: " + boardName);
    }

    @Test
    @DisplayName("IT_Board: Affichage de la page du Board (ID 1)")
    public void testViewBoardPage() {
        // NOTE: Si le Board ID 1 n'est pas créé par défaut, ce test peut échouer.
        // Puisque vos autres tests créent des boards, l'ID 1 est généralement garanti au premier lancement.
        String boardId = "1";
        driver.get(getBaseUrl() + "/boards/" + boardId);

        String pageSource = driver.getPageSource();

        // Vérifie la présence d'éléments typiques d'un Board
        assertTrue(pageSource.contains("board"), "La page /boards/{id} ne semble pas afficher un board");

        // Vérifie la présence d'une colonne par défaut (BACKLOG)
        assertTrue(pageSource.contains("BACKLOG"),
                "La colonne BACKLOG n'est pas présente sur la page");
    }

}