package tests;

import base.BaseTest;
import org.openqa.selenium.By;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import java.time.Duration;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import pages.HomePage;
import pages.ProductPage;

import static utils.DriverFactory.driver;

public class SearchTests extends BaseTest {

    @Test
    public void homePageTitleTest() {
        new WebDriverWait(driver, Duration.ofSeconds(20)).until(d -> !d.getTitle().trim().isEmpty());
        Assert.assertFalse(driver.getTitle().trim().isEmpty(), "Home page title should not be empty");
    }

    @Test
    public void homePageHasAmazonTitleTest() {
        new WebDriverWait(driver, Duration.ofSeconds(20)).until(d -> d.getTitle().toLowerCase().contains("amazon"));
        Assert.assertTrue(driver.getTitle().toLowerCase().contains("amazon"), "Amazon home page title should contain Amazon");
    }

    @DataProvider(name = "products")
    public Object[][] products() {
        return new Object[][]{
                {"iPhone 15"},
                {"MacBook Air"},
                {"wireless headphones"}
        };
    }

    @Test(dataProvider = "products")
    public void searchProductDataTest(String product) {
        HomePage home = new HomePage(driver);
        ProductPage productPage = new ProductPage(driver);

        home.searchProduct(product);
        productPage.openFirstProduct();

        String firstWord = product.split(" ")[0].toLowerCase();
        Assert.assertTrue(driver.getTitle().toLowerCase().contains(firstWord));
    }

    @Test(dataProvider = "products")
    public void searchResultsShowMatchesTest(String product) {
        HomePage home = new HomePage(driver);

        home.searchProduct(product);

        new WebDriverWait(driver, Duration.ofSeconds(20))
                .until(ExpectedConditions.presenceOfElementLocated(By.cssSelector(".s-main-slot .s-result-item h2 a span")));

        Assert.assertTrue(driver.getCurrentUrl().contains("s?k="), "Search results URL should contain the search query pattern");
        Assert.assertFalse(driver.findElements(By.cssSelector(".s-main-slot .s-result-item h2 a span")).isEmpty(),
                "Search results should show at least one product");
    }

    @Test(dataProvider = "products")
    public void productPageOpensFromFirstResultTest(String product) {
        HomePage home = new HomePage(driver);
        ProductPage productPage = new ProductPage(driver);

        home.searchProduct(product);
        productPage.openFirstProduct();

        new WebDriverWait(driver, Duration.ofSeconds(20)).until(d -> d.getCurrentUrl().contains("/dp/"));
        Assert.assertTrue(driver.getCurrentUrl().contains("/dp/"), "Product page URL should contain /dp/");
    }
}
