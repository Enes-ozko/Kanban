package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.junit.jupiter.api.*;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class BoardColumnCreationIT {

    private WebDriver driver;
    private String host;
    private String port;

    @BeforeAll
    public void setupWebDriver() throws Exception {
        host = System.getProperty("host", "localhost");
        port = System.getProperty("servlet.port", "9091");

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");

        // Si vous voulez voir le test, assurez-vous de NE PAS être en headless
        // options.addArguments("--headless=new");

        String remoteProperty = System.getProperty("selenium.remote.browser");
        if (remoteProperty != null && "true".equalsIgnoreCase(remoteProperty)) {
            driver = new org.openqa.selenium.remote.RemoteWebDriver(
                    new java.net.URL("http://selenium:4444"), options);
        } else {
            io.github.bonigarcia.wdm.WebDriverManager.chromedriver().setup();
            driver = new org.openqa.selenium.chrome.ChromeDriver(options);
        }

        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(5));
        driver.manage().window().maximize();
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
    @DisplayName("IT_01: Création et Affichage")
    public void testColumnCreationAndDisplay() throws InterruptedException {
        // (Code inchangé, voir versions précédentes pour gain de place)
        driver.get(getBaseUrl() + "/boards");
        String uniqueBoardName = "IT Board 1 " + System.currentTimeMillis();
        driver.findElement(By.name("name")).sendKeys(uniqueBoardName);
        driver.findElement(By.cssSelector("button[type='submit']")).click();
        driver.findElement(By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + uniqueBoardName + "')]]")).click();
        driver.findElement(By.xpath("//a[contains(@href, '/columns/new')]")).click();
        driver.findElement(By.name("name")).sendKeys("Ma Colonne Test");
        driver.findElement(By.xpath("//button[@type='submit']")).click();
        Assertions.assertNotNull(driver.findElement(By.xpath("//div[contains(@class, 'column-title') and contains(text(), 'Ma Colonne Test')]")));
    }

    @Test
    @DisplayName("IT_02: Edition et Suppression")
    public void testColumnLifecycle_EditAndDelete() throws InterruptedException {
        // (Code inchangé)
        driver.get(getBaseUrl() + "/boards");
        String boardName = "IT Lifecycle " + System.currentTimeMillis();
        driver.findElement(By.name("name")).sendKeys(boardName);
        driver.findElement(By.cssSelector("button[type='submit']")).click();
        driver.findElement(By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + boardName + "')]]")).click();
        driver.findElement(By.xpath("//a[contains(@href, '/columns/new')]")).click();
        driver.findElement(By.name("name")).sendKeys("ColOriginale");
        driver.findElement(By.xpath("//button[@type='submit']")).click();

        WebElement column = driver.findElement(By.xpath("//div[contains(@class, 'column') and .//div[contains(text(), 'ColOriginale')]]"));
        column.findElement(By.xpath(".//a[contains(text(), 'Edit')]")).click();

        driver.findElement(By.name("name")).clear();
        driver.findElement(By.name("name")).sendKeys("ColModifiee");
        driver.findElement(By.xpath("//button[@type='submit']")).click();
        Thread.sleep(500);

        column = driver.findElement(By.xpath("//div[contains(@class, 'column') and .//div[contains(text(), 'ColModifiee')]]"));
        column.findElement(By.xpath(".//button[contains(text(), 'DELETE')]")).click();
        try { driver.switchTo().alert().accept(); } catch (Exception e) {}
        Thread.sleep(500);
        Assertions.assertFalse(driver.getPageSource().contains("ColModifiee"));
    }

    // --- TEST 3 : DRAG AND DROP VISUEL ET ROBUSTE ---
    @Test
    @DisplayName("IT_03: Déplacement de colonne par Drag and Drop")
    public void testColumnMove_DragAndDrop() throws InterruptedException {
        // 1. Setup Board
        driver.get(getBaseUrl() + "/boards");
        String boardName = "DnD Cols " + System.currentTimeMillis();
        driver.findElement(By.name("name")).sendKeys(boardName);
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(20));
        WebElement boardCard = wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + boardName + "')]]")
        ));
        boardCard.click();

        // 2. Créer 2 colonnes personnalisées
        createColumnSafe("Col A");
        createColumnSafe("Col B");

        // 3. Attendre l'affichage correct des titres de colonnes dans l'entête
        wait.until(d -> {
            List<WebElement> cols = d.findElements(By.cssSelector(".grid-row.grid-header .column-header-cell .column-title"));
            String allText = cols.stream()
                    .map(WebElement::getText)
                    .map(String::toUpperCase)
                    .collect(Collectors.joining(", "));
            return allText.contains("COL A") && allText.contains("COL B");
        });

        // 4. Identifier Source et Cible et leurs Index dans la ligne d'entête
        List<WebElement> columns = driver.findElements(By.cssSelector(".grid-row.grid-header .column-header-cell"));

        WebElement colA = null;
        WebElement colB = null;
        int indexA = -1;
        int indexB = -1;

        for (int i = 0; i < columns.size(); i++) {
            String text = columns.get(i).getText().toUpperCase();
            if (text.contains("COL A")) { colA = columns.get(i); indexA = i; }
            if (text.contains("COL B")) { colB = columns.get(i); indexB = i; }
        }

        Assertions.assertNotNull(colA, "Col A non trouvée");
        Assertions.assertNotNull(colB, "Col B non trouvée");

        // 5. Scroll et Mise en évidence visuelle (POUR VOS YEUX)
        JavascriptExecutor js = (JavascriptExecutor) driver;
        js.executeScript("arguments[0].scrollIntoView({block: 'center'});", colA);

        // On determine le mouvement
        boolean movingBtoA = (indexA < indexB);
        WebElement source, target;
        double dropPositionRatio;

        if (movingBtoA) {
            // Cas B (droite) vers A (gauche)
            // On veut que B passe AVANT A.
            // On doit dropper sur la partie GAUCHE de A.
            System.out.println("DEBUG: Déplacement Droite -> Gauche (B vers A)");
            source = colB;
            target = colA;
            dropPositionRatio = 0.25; // 25% de la largeur (Gauche)
        } else {
            // Cas A (gauche) vers B (droite)
            // On veut que A passe APRES B.
            // On doit dropper sur la partie DROITE de B.
            System.out.println("DEBUG: Déplacement Gauche -> Droite (A vers B)");
            source = colA;
            target = colB;
            dropPositionRatio = 0.75; // 75% de la largeur (Droite)
        }

        // --- VISUEL : Coloriage des éléments avant le mouvement ---
        js.executeScript("arguments[0].style.border='5px solid red'; arguments[0].style.backgroundColor='#ffebee';", source);
        js.executeScript("arguments[0].style.border='5px solid green'; arguments[0].style.backgroundColor='#e8f5e9';", target);

        System.out.println("--- PAUSE DE 2 SECONDES : REGARDEZ LES BORDURES ROUGE ET VERTE ---");
        Thread.sleep(2000); // Pause pour que vous voyiez qui est qui

        // 6. Script JS de Drag & Drop avec calcul dynamique de la cible
        String dndScriptWithCoordinates =
                "var src = arguments[0];" +
                        "var tgt = arguments[1];" +
                        "var ratio = arguments[2];" + // On passe le ratio (0.25 ou 0.75)
                        "var dataTransfer = new DataTransfer();" +
                        "var rect = tgt.getBoundingClientRect();" +

                        // Calcul précis de X selon si on veut insérer avant ou après
                        "var x = rect.left + (rect.width * ratio);" +
                        "var y = rect.top + (rect.height / 2);" +

                        "var emit = function(event, element, clientX, clientY) {" +
                        "    var evt = new MouseEvent(event, {" +
                        "        bubbles: true, cancelable: true, view: window," +
                        "        clientX: clientX, clientY: clientY" +
                        "    });" +
                        "    evt.dataTransfer = dataTransfer;" +
                        "    element.dispatchEvent(evt);" +
                        "};" +

                        "emit('dragstart', src, x, y);" +
                        "emit('dragenter', tgt, x, y);" +
                        "emit('dragover', tgt, x, y);" + // C'est ici que board.html vérifie le clientX
                        "emit('drop', tgt, x, y);" +
                        "emit('dragend', src, x, y);";

        js.executeScript(dndScriptWithCoordinates, source, target, dropPositionRatio);

        // --- PAUSE DE 2 SECONDES : REGARDEZ LE RÉSULTAT ---
        System.out.println("--- PAUSE DE 2 SECONDES : LE MOUVEMENT A EU LIEU ---");
        Thread.sleep(2000);

        // 7. Vérification : relire l'ordre des colonnes dans la ligne d'entête
        List<WebElement> columnsAfter = driver.findElements(By.cssSelector(".grid-row.grid-header .column-header-cell"));

        int newIndexA = -1, newIndexB = -1;

        for (int i = 0; i < columnsAfter.size(); i++) {
            String text = columnsAfter.get(i).getText().toUpperCase();
            if (text.contains("COL A")) newIndexA = i;
            if (text.contains("COL B")) newIndexB = i;
        }

        System.out.println("DEBUG: Index finaux -> A: " + newIndexA + ", B: " + newIndexB);

        if (movingBtoA) {
            Assertions.assertTrue(newIndexB < newIndexA, "ERREUR VISUELLE : Col B aurait du passer à GAUCHE de Col A");
        } else {
            Assertions.assertTrue(newIndexA > newIndexB, "ERREUR VISUELLE : Col A aurait du passer à DROITE de Col B");
        }
    }

    private void createColumnSafe(String name) {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(20));

        WebElement btn = wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//a[contains(@href, '/columns/new')]")));
        btn.click();

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("name"))).sendKeys(name);
        driver.findElement(By.xpath("//button[@type='submit']")).click();

        // Attente robuste du titre
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//div[contains(@class, 'column-title') and contains(text(), '" + name + "')]")
        ));
    }
    // DANS BoardColumnCreationIT.java (ajoutez ce test)

    @Test
    @DisplayName("IT_04: Création d'une double colonne (Split)")
    public void testSplitColumnCreation() throws InterruptedException {
        driver.get(getBaseUrl() + "/boards");
        String uniqueBoardName = "IT Split Board " + System.currentTimeMillis();
        driver.findElement(By.name("name")).sendKeys(uniqueBoardName);
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + uniqueBoardName + "')]]")
        )).click();

        // 1. Accès au formulaire
        driver.findElement(By.xpath("//a[contains(@href, '/columns/new')]")).click();

        // 2. Remplir le nom et la limite WIP
        driver.findElement(By.name("name")).sendKeys("DEV Pipeline");
        driver.findElement(By.name("maxStories")).clear();
        driver.findElement(By.name("maxStories")).sendKeys("3");

        // 3. Cocher la case 'isSplit'
        driver.findElement(By.id("isSplit")).click();

        // 4. Soumettre
        driver.findElement(By.xpath("//button[@type='submit']")).click();
        Thread.sleep(1000); // Laisser le temps au re-rendu

        // 5. Vérification visuelle (recherche du bloc fusionné)
        WebElement splitHeader = wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//div[contains(@class, 'column-group-header') and .//div[contains(text(), 'DEV Pipeline')]]")
        ));

        // Vérification des sous-titres (Doing/Done) à l'intérieur du bloc
        Assertions.assertTrue(splitHeader.getText().toUpperCase().contains("DOING"), "Le sous-titre DOING manque.");
        Assertions.assertTrue(splitHeader.getText().toUpperCase().contains("DONE"), "Le sous-titre DONE manque.");

        // Vérification que les deux colonnes physiques existent (elles sont cachées/fusionnées, mais leurs cellules sont là)
        // La colonne DONE individuelle ne devrait pas être visible en en-tête
        Assertions.assertFalse(driver.getPageSource().contains("DEV Pipeline - DONE"), "Le nom de la sous-colonne DONE ne devrait pas apparaître seul.");

        // Vérifier qu'il y a un seul bloc large à la place des deux
        Assertions.assertTrue(splitHeader.getAttribute("style").contains("min-width: 520px"), "La colonne fusionnée n'est pas la bonne largeur.");
    }

}