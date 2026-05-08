package tests;

import base.BaseTest;
import org.testng.Assert;
import org.testng.annotations.Test;
import pages.HomePage;
import pages.ProductPage;

import static utils.DriverFactory.driver;

public class AmazonTests extends BaseTest {

    @Test
    public void searchProductTest() {

        HomePage home = new HomePage(driver);
        ProductPage product = new ProductPage(driver);

        home.searchProduct("iPhone 15");

        product.openFirstProduct();

        Assert.assertTrue(driver.getTitle().toLowerCase().contains("iphone"));
    }
}
