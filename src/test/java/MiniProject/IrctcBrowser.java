package MiniProject;

import java.io.FileOutputStream;
import java.io.FileReader;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Scanner;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.chromium.ChromiumDriver;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedCondition;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class IrctcBrowser {
    public static WebDriver driver;

    public static void main(String[] args) throws Exception {

        // ========= 1) Ask user which browser to use =========
        Scanner sc = new Scanner(System.in);
        System.out.println("Choose Browser to run:");
        System.out.println("1) Chrome");
        System.out.println("2) Edge");
        System.out.print("Enter option : ");

        String choice = sc.nextLine().trim();
        sc.close();

        // ========= 2) Create driver based on choice =========
        switch (choice) {
            case "edge": {
                EdgeOptions options = new EdgeOptions();
                options.addArguments("--disable-notifications", "--start-maximized");
                driver = new EdgeDriver(options);
                break;
            }
            case "chrome":
            default: {
                ChromeOptions options = new ChromeOptions();
                options.addArguments("--disable-notifications", "--start-maximized");
                driver = new ChromeDriver(options);
                break;
            }
        }

        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(15));
        JavascriptExecutor js = (JavascriptExecutor) driver;
        Actions actions = new Actions(driver);

        try {
                driver.get("https://www.irctc.co.in/nget/train-search");
                wait.until((ExpectedCondition<Boolean>) wd ->
                    ((JavascriptExecutor) wd).executeScript("return document.readyState").equals("complete")
                );
            if (driver.getTitle().toLowerCase().contains("irctc")) {
                System.out.println("Page Verified: IRCTC opened successfully.");
            }

            // 1. Initial Dialog Handling
            try {
                WebElement okBtn = wait.until(ExpectedConditions
                        .visibilityOfElementLocated(By.xpath("//button[normalize-space()='OK' or normalize-space()='Accept']")));
                okBtn.click();
            } catch (TimeoutException te) {
                System.out.println("No initial OK/Accept dialog found.");
            }

            // 2. From Station
            WebElement fromInput = wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//input[@aria-controls='pr_id_1_list']")));
            fromInput.sendKeys("Hyd");

            WebElement fromOption = wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//li[contains(.,'HYB')]")));
            fromOption.click();
            Thread.sleep(1000);

            // 3. To Station
            WebElement toInput = wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("//input[@placeholder='To' and @role='searchbox'] | //input[@aria-controls='pr_id_2_list']")));
            toInput.sendKeys("Pune");
            WebElement toOption = wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//li[contains(.,'PUNE JN - PUNE')]")));
            toOption.click();
            Thread.sleep(1000);

            // 4. Date Selection Logic (Target Date + 4 Days)
            LocalDate targetDate = LocalDate.now().plusDays(4);
            String formattedDate = targetDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));

            WebElement dateInput = wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//*[@id=\"jDate\"]/span/input")));

            dateInput.click();
            Thread.sleep(1000);

            dateInput.sendKeys(Keys.chord(Keys.CONTROL, "a"), Keys.BACK_SPACE);
            Thread.sleep(1000);

            dateInput.sendKeys(formattedDate);
            Thread.sleep(1000);

            dateInput.sendKeys(Keys.TAB);
            dateInput.sendKeys(Keys.ESCAPE);
            Thread.sleep(1000);

            // 5. Class Selection
            driver.findElement(By.xpath("//p-dropdown[@id='journeyClass']")).click();
            WebElement sleeper = wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//li[contains(.,'Sleeper (SL)')]")));
            sleeper.click();
            Thread.sleep(1000);

            // 6. PWD Checkbox and Custom Popup
            WebElement pwdCheckbox = driver.findElement(By.xpath("//label[text()='Person With Disability Concession']"));
            pwdCheckbox.click();
            Thread.sleep(1000);

            WebElement okButton = wait.until(ExpectedConditions.elementToBeClickable(
                    By.xpath("/html/body/app-root/app-home/div[2]/div/app-main-page/div/div/div[1]/div[1]/div/app-jp-input/p-confirmdialog/div/div/div[3]/button/span[2]")));
            okButton.click();
            Thread.sleep(1000);

            // 7. Search Trains
            driver.findElement(By.xpath("//button[@type='submit']")).click();

            // 8. Wait for results to load
            wait.until(ExpectedConditions.visibilityOfElementLocated(By.className("train-heading")));
            List<WebElement> trainNames = driver.findElements(By.className("train-heading"));

            System.out.println("Total Trains Found: " + trainNames.size());
            for (WebElement train : trainNames) {
                System.out.println("Train: " + train.getText());
            }

            // 9. (Optional placeholder loop)
            for (int i = 0; i < trainNames.size(); i++) {
                WebElement trainCard = trainNames.get(i);
                // (You can add per-train actions here if needed)
            }

            Thread.sleep(5000);

            // 10. FULL PAGE SCREENSHOT using Chromium CDP (works for Chrome & Edge)
            ChromiumDriver chromium = (ChromiumDriver) driver;

            Map<String, Object> metrics = chromium.executeCdpCommand("Page.getLayoutMetrics", Map.of());
            @SuppressWarnings("unchecked")
            Map<String, Object> contentSize = (Map<String, Object>) metrics.get("contentSize");

            Map<String, Object> screenshotParams = Map.of(
                "captureBeyondViewport", true,
                "fromSurface", true
            );

            String base64Screenshot = (String) chromium.executeCdpCommand("Page.captureScreenshot", screenshotParams).get("data");
            byte[] decodedScreenshot = Base64.getDecoder().decode(base64Screenshot);

            try (FileOutputStream fos = new FileOutputStream("./IRCTC_Full_Results.png")) {
                fos.write(decodedScreenshot);
            }
            Thread.sleep(1000);

        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            driver.quit();
        }
    }
}









