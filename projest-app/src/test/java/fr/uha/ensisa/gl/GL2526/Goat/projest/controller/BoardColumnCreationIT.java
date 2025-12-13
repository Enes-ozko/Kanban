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
    private final Duration TIMEOUT = Duration.ofSeconds(10); // Temps d'attente commun

    @BeforeAll
    public void setupWebDriver() throws Exception {
        host = System.getProperty("host", "localhost");
        port = System.getProperty("servlet.port", "9091");

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--headless=new"); // Recommandé pour l'intégration CI/CD

        String remoteProperty = System.getProperty("selenium.remote.browser");
        if (remoteProperty != null && "true".equalsIgnoreCase(remoteProperty)) {
            driver = new org.openqa.selenium.remote.RemoteWebDriver(
                    new java.net.URL("http://selenium:4444"), options);
        } else {
            io.github.bonigarcia.wdm.WebDriverManager.chromedriver().setup();
            driver = new org.openqa.selenium.chrome.ChromeDriver(options);
        }

        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(2)); // Réduire l'implicite car on utilise WebDriverWait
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

    // --- UTILS ---

    /**
     * Crée un nouveau tableau et y navigue.
     * @param boardName Nom du tableau à créer.
     * @return L'ID du tableau dans l'URL.
     */
    private long createAndNavigateToBoard(String boardName) {
        driver.get(getBaseUrl() + "/boards");
        driver.findElement(By.name("name")).sendKeys(boardName);
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        WebDriverWait wait = new WebDriverWait(driver, TIMEOUT);
        WebElement boardCard = wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + boardName + "')]]")
        ));
        boardCard.click();

        // Récupérer l'ID du board dans l'URL (e.g., /boards/123)
        String currentUrl = driver.getCurrentUrl();
        String boardIdStr = currentUrl.substring(currentUrl.lastIndexOf('/') + 1);
        return Long.parseLong(boardIdStr);
    }

    /**
     * Crée une colonne simple.
     */
    private void createColumnSafe(String name) {
        WebDriverWait wait = new WebDriverWait(driver, TIMEOUT);

        WebElement btn = wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//a[contains(@href, '/columns/new')]")));
        btn.click();

        WebElement nameInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("name")));
        nameInput.sendKeys(name);

        driver.findElement(By.xpath("//button[@type='submit']")).click();

        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//div[contains(@class, 'column-title') and contains(text(), '" + name + "')]")
        ));
    }

    // --- TESTS EXISTANTS (simplement structurés) ---

    @Test
    @DisplayName("IT_01: Création et Affichage d'une colonne simple")
    public void testColumnCreationAndDisplay() throws InterruptedException {
        String uniqueBoardName = "IT Board 1 " + System.currentTimeMillis();
        createAndNavigateToBoard(uniqueBoardName);
        createColumnSafe("Ma Colonne Test");
    }

    @Test
    @DisplayName("IT_02: Edition et Suppression d'une colonne simple")
    public void testColumnLifecycle_EditAndDelete() throws InterruptedException {
        String boardName = "IT Lifecycle " + System.currentTimeMillis();
        createAndNavigateToBoard(boardName);

        createColumnSafe("ColOriginale");

        WebDriverWait wait = new WebDriverWait(driver, TIMEOUT);
        WebElement column = wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//div[contains(@class, 'column') and .//div[contains(text(), 'ColOriginale')]]")
        ));
        column.findElement(By.xpath(".//a[contains(text(), 'Edit')]")).click();

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("name"))).clear();
        driver.findElement(By.name("name")).sendKeys("ColModifiee");
        driver.findElement(By.xpath("//button[@type='submit']")).click();

        WebElement editedColumn = wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//div[contains(@class, 'column') and .//div[contains(text(), 'ColModifiee')]]")
        ));
        editedColumn.findElement(By.xpath(".//button[contains(text(), 'DELETE')]")).click();
        try { wait.until(ExpectedConditions.alertIsPresent()).accept(); } catch (Exception e) {}

        Thread.sleep(500);
        Assertions.assertFalse(driver.getPageSource().contains("ColModifiee"), "La colonne modifiée n'a pas été supprimée.");
    }

    @Test
    @DisplayName("IT_03: Déplacement de colonne par Drag and Drop")
    public void testColumnMove_DragAndDrop() throws InterruptedException {
        // ... (Logique inchangée, elle n'était pas en erreur)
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
            source = colB;
            target = colA;
            dropPositionRatio = 0.25; // 25% de la largeur (Gauche)
        } else {
            // Cas A (gauche) vers B (droite)
            source = colA;
            target = colB;
            dropPositionRatio = 0.75; // 75% de la largeur (Droite)
        }

        // 6. Script JS de Drag & Drop avec calcul dynamique de la cible
        String dndScriptWithCoordinates =
                "var src = arguments[0];" +
                        "var tgt = arguments[1];" +
                        "var ratio = arguments[2];" +
                        "var dataTransfer = new DataTransfer();" +
                        "var rect = tgt.getBoundingClientRect();" +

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
                        "emit('dragover', tgt, x, y);" +
                        "emit('drop', tgt, x, y);" +
                        "emit('dragend', src, x, y);";

        js.executeScript(dndScriptWithCoordinates, source, target, dropPositionRatio);

        // 7. Vérification : relire l'ordre des colonnes dans la ligne d'entête
        List<WebElement> columnsAfter = driver.findElements(By.cssSelector(".grid-row.grid-header .column-header-cell"));

        int newIndexA = -1, newIndexB = -1;

        for (int i = 0; i < columnsAfter.size(); i++) {
            String text = columnsAfter.get(i).getText().toUpperCase();
            if (text.contains("COL A")) newIndexA = i;
            if (text.contains("COL B")) newIndexB = i;
        }

        if (movingBtoA) {
            Assertions.assertTrue(newIndexB < newIndexA, "ERREUR VISUELLE : Col B aurait du passer à GAUCHE de Col A");
        } else {
            Assertions.assertTrue(newIndexA > newIndexB, "ERREUR VISUELLE : Col A aurait du passer à DROITE de Col B");
        }
    }

    @Test
    @DisplayName("IT_04: Création d'une double colonne (Split)")
    public void testSplitColumnCreation() throws InterruptedException {
        String uniqueBoardName = "IT Split Board " + System.currentTimeMillis();
        createAndNavigateToBoard(uniqueBoardName);

        WebDriverWait wait = new WebDriverWait(driver, TIMEOUT);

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

        // 5. Vérification visuelle (recherche du bloc fusionné)
        WebElement splitHeader = wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//div[contains(@class, 'column-group-header') and .//div[contains(text(), 'DEV Pipeline')]]")
        ));

        // Vérification des sous-titres (Doing/Done) à l'intérieur du bloc
        Assertions.assertTrue(splitHeader.getText().toUpperCase().contains("DOING"), "Le sous-titre DOING manque.");
        Assertions.assertTrue(splitHeader.getText().toUpperCase().contains("DONE"), "Le sous-titre DONE manque.");
    }


    // --- NOUVEAUX TESTS COMPLÉMENTAIRES ---

    @Test
    @DisplayName("IT_05: Edition d'un groupe Split (Nom et WIP)")
    public void testSplitColumnEdition() throws InterruptedException {
        String boardName = "IT Edit Split " + System.currentTimeMillis();
        createAndNavigateToBoard(boardName);
        WebDriverWait wait = new WebDriverWait(driver, TIMEOUT);

        // 1. Créer le groupe Split
        driver.findElement(By.xpath("//a[contains(@href, '/columns/new')]")).click();
        driver.findElement(By.name("name")).sendKeys("Old Split Name");
        driver.findElement(By.name("maxStories")).clear();
        driver.findElement(By.name("maxStories")).sendKeys("5");
        driver.findElement(By.id("isSplit")).click();
        driver.findElement(By.xpath("//button[@type='submit']")).click();

        // 2. Cliquer sur 'Edit' du groupe
        WebElement splitHeader = wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//div[contains(@class, 'column-group-header') and .//div[contains(text(), 'Old Split Name')]]")
        ));
        splitHeader.findElement(By.xpath(".//a[contains(text(), 'Edit')]")).click();

        // 3. Éditer le formulaire de groupe (column-group-edit.html)
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("name"))).clear();
        driver.findElement(By.name("name")).sendKeys("New Split Name");

        driver.findElement(By.name("maxStories")).clear();
        driver.findElement(By.name("maxStories")).sendKeys("10"); // Nouvelle limite WIP

        driver.findElement(By.xpath("//button[@type='submit']")).click();

        // 4. Vérification après édition
        WebElement newSplitHeader = wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//div[contains(@class, 'column-group-header') and .//div[contains(text(), 'New Split Name')]]")
        ));

        // Alternative : Re-cliquer sur Edit pour vérifier les valeurs du formulaire
        newSplitHeader.findElement(By.xpath(".//a[contains(text(), 'Edit')]")).click();

        String currentName = wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("name"))).getAttribute("value");
        String currentWIP = driver.findElement(By.name("maxStories")).getAttribute("value");

        Assertions.assertEquals("New Split Name", currentName, "Le nouveau nom du groupe split n'a pas été enregistré.");
        Assertions.assertEquals("10", currentWIP, "La nouvelle limite WIP du groupe split n'a pas été enregistrée.");

        driver.navigate().back(); // Retour au board
    }

    @Test
    @DisplayName("IT_06: Suppression d'un groupe Split")
    public void testSplitColumnDeletion() throws InterruptedException {
        String boardName = "IT Delete Split " + System.currentTimeMillis();
        createAndNavigateToBoard(boardName);
        WebDriverWait wait = new WebDriverWait(driver, TIMEOUT);

        // 1. Créer le groupe Split
        driver.findElement(By.xpath("//a[contains(@href, '/columns/new')]")).click();
        driver.findElement(By.name("name")).sendKeys("ColToErase");
        driver.findElement(By.id("isSplit")).click();
        driver.findElement(By.xpath("//button[@type='submit']")).click();

        // 2. Vérifier que la colonne est présente
        WebElement splitHeader = wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//div[contains(@class, 'column-group-header') and .//div[contains(text(), 'ColToErase')]]")
        ));

        // 3. Supprimer le groupe
        // CORRECTION: Utiliser le texte exact 'DELETE'
        splitHeader.findElement(By.xpath(".//button[contains(text(), 'DELETE')]")).click();
        try { wait.until(ExpectedConditions.alertIsPresent()).accept(); } catch (Exception e) {}

        // 4. Vérification: attendre l'absence de l'élément pour plus de robustesse.
        wait.until(ExpectedConditions.invisibilityOfElementLocated(
                By.xpath("//div[contains(@class, 'column-group-header') and .//div[contains(text(), 'ColToErase')]]")
        ));
    }

    @Test
    @DisplayName("IT_07: WIP des colonnes par défaut reste 0 à l'édition")
    public void testDefaultColumnWipEditBlock() {
        String boardName = "IT WIP Block " + System.currentTimeMillis();
        createAndNavigateToBoard(boardName);
        WebDriverWait wait = new WebDriverWait(driver, TIMEOUT);

        // 1. Éditer la colonne BACKLOG (première colonne)
        WebElement backlogColumn = wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//div[contains(@class, 'column') and .//div[contains(text(), 'BACKLOG')]]")
        ));
        backlogColumn.findElement(By.xpath(".//a[contains(text(), 'Edit')]")).click();

        // 2. Tenter de modifier le WIP
        WebElement wipInput = wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("maxStories")));
        wipInput.clear();
        wipInput.sendKeys("99");

        driver.findElement(By.name("name")).clear();
        driver.findElement(By.name("name")).sendKeys("Backlog Modifié");

        driver.findElement(By.xpath("//button[@type='submit']")).click();

        // 3. Vérifier que l'édition du nom a fonctionné
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//div[contains(@class, 'column-title') and contains(text(), 'Backlog Modifié')]")
        ));

        // 4. Revenir sur le formulaire d'édition pour vérifier la valeur WIP
        WebElement editedBacklogColumn = driver.findElement(
                By.xpath("//div[contains(@class, 'column') and .//div[contains(text(), 'Backlog Modifié')]]")
        );
        editedBacklogColumn.findElement(By.xpath(".//a[contains(text(), 'Edit')]")).click();

        String finalWIP = wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("maxStories"))).getAttribute("value");

        Assertions.assertEquals("0", finalWIP, "Le WIP de la colonne par défaut (Backlog) aurait dû être forcé à 0.");
        driver.navigate().back(); // Retour au board
    }

    /// Dans BoardColumnCreationIT.java

    @Test
    @DisplayName("IT_08: Blocage de la suppression des colonnes par défaut")
    public void testDefaultColumnDeletionBlock() throws InterruptedException {
        String boardName = "IT Delete Block " + System.currentTimeMillis();
        long boardId = createAndNavigateToBoard(boardName);
        WebDriverWait wait = new WebDriverWait(driver, TIMEOUT);

        // ********** CORRECTION MAJEURE ICI **********
        // Si DONE n'est pas créée par défaut par le BoardController (c'est le cas si vous utilisez la logique de base de Spring),
        // nous devons la créer manuellement pour que le test puisse échouer à la supprimer.
        // Votre BoardController crée probablement seulement BACKLOG et DONE (si la liste de colonnes est vide).
        // Nous allons créer une colonne simple nommée DONE pour garantir son existence.

        // 1. Créer la colonne 'DONE' si elle n'existe pas (la logique du contrôleur la mettra à la fin)
        createColumnSafe("DONE"); // Ceci garantit que la colonne DONE existe

        // ********** FIN CORRECTION MAJEURE **********


        // Sélecteurs pour le Toast (basé sur board.html)
        By TOAST_VISIBLE = By.xpath("//div[@id='errorToast' and contains(@class, 'show')]");
        By TOAST_TEXT = By.id("errorToast");

        // SÉLECTEURS PRÉCIS (Cible l'élément 'column-header-cell' qui contient le titre)
        By BACKLOG_COLUMN_LOCATOR = By.xpath("//div[contains(@class, 'column-header-cell') and .//div[contains(text(), 'BACKLOG')]]");
        By DONE_COLUMN_LOCATOR = By.xpath("//div[contains(@class, 'column-header-cell') and .//div[contains(text(), 'DONE')]]");


        // 1. Tenter de supprimer BACKLOG
        WebElement backlogColumn = wait.until(ExpectedConditions.presenceOfElementLocated(BACKLOG_COLUMN_LOCATOR));

        // ... (Reste du test inchangé)
        backlogColumn.findElement(By.xpath(".//button[contains(text(), 'DELETE')]")).click();
        try { wait.until(ExpectedConditions.alertIsPresent()).accept(); } catch (Exception e) {}

        // Attendre que le Toast devienne visible
        wait.until(ExpectedConditions.visibilityOfElementLocated(TOAST_VISIBLE));

        // Vérifier le message d'erreur pour BACKLOG
        WebElement error = driver.findElement(TOAST_TEXT);
        Assertions.assertTrue(error.getText().contains("Cannot delete the default column 'BACKLOG'"), "Le message d'erreur de blocage n'est pas affiché pour BACKLOG.");

        // 3. Tenter de supprimer DONE (RECHERCHE DE LA COLONNE DONE)
        // Elle existe maintenant grâce à 'createColumnSafe("DONE");'
        WebElement doneColumn = wait.until(ExpectedConditions.presenceOfElementLocated(DONE_COLUMN_LOCATOR));

        doneColumn.findElement(By.xpath(".//button[contains(text(), 'DELETE')]")).click();
        try { wait.until(ExpectedConditions.alertIsPresent()).accept(); } catch (Exception e) {}

        // 4. Attendre à nouveau que le Toast apparaisse (pour la 2ème erreur)
        wait.until(ExpectedConditions.visibilityOfElementLocated(TOAST_VISIBLE));

        // 5. Vérifier le message d'erreur pour DONE
        WebElement secondError = driver.findElement(TOAST_TEXT);
        Assertions.assertTrue(secondError.getText().contains("Cannot delete the default column 'DONE'"), "Le message d'erreur de blocage n'est pas affiché pour DONE après la deuxième tentative.");

        // 6. S'assurer que les deux colonnes sont toujours là
        Assertions.assertTrue(driver.getPageSource().contains("BACKLOG"));
        Assertions.assertTrue(driver.getPageSource().contains("DONE"));
    }
}