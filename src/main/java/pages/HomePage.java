package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;

public class HomePage {

    WebDriver driver;
    WebDriverWait wait;

    public HomePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(20));
    }

    By searchBox = By.id("twotabsearchtextbox");
    By searchBtn = By.id("nav-search-submit-button");

    public void searchProduct(String product) {

        try {
            wait.until(ExpectedConditions.elementToBeClickable(searchBox));
            driver.findElement(searchBox).sendKeys(product);
            driver.findElement(searchBtn).click();
        } catch (Exception e) {
            // retry once after refresh in case of transient overlay/popups
            driver.navigate().refresh();
            wait.until(ExpectedConditions.elementToBeClickable(searchBox));
            driver.findElement(searchBox).sendKeys(product);
            driver.findElement(searchBtn).click();
        }
    }
}
