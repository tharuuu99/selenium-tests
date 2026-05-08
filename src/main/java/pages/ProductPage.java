package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class ProductPage {

    WebDriver driver;

    public ProductPage(WebDriver driver) {
        this.driver = driver;
    }

    By firstProduct = By.cssSelector(".s-main-slot .s-title-instructions-style");

    public void openFirstProduct() {
        driver.findElements(firstProduct).get(0).click();
    }
}
