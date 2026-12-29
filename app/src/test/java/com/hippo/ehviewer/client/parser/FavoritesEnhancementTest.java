package com.hippo.ehviewer.client.parser;

import com.hippo.ehviewer.Settings;
import com.hippo.ehviewer.client.EhEngine;
import com.hippo.ehviewer.client.data.GalleryDetail;
import com.hippo.ehviewer.ui.scene.download.part.DownloadPaginationController;
import com.hippo.ehviewer.util.TagTranslationUtil;
import com.hippo.util.AppHelper;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class FavoritesEnhancementTest {

    @Test
    public void testFavoritesParserCategoriesAndOrder() {
        StringBuilder html = new StringBuilder("<html><body><div class=\"ido\">");
        for (int i = 0; i < 10; i++) {
            html.append("<div class=\"fp\" onclick=\"document.location='https://e-hentai.org/favorites.php?favcat=")
                    .append(i)
                    .append("'\">")
                    .append("<div>").append(i == 0 ? "1,234" : String.valueOf(i)).append("</div>")
                    .append("<div class=\"i\"></div>")
                    .append("<div>Slot ").append(i).append("</div>")
                    .append("</div>");
        }
        html.append("<div class=\"fp fps\"><div>Show All Favorites</div></div>");
        html.append("<div class=\"searchnav\"><select>")
                .append("<option value=\"p\">Published</option>")
                .append("<option value=\"f\" selected=\"selected\">Favorited</option>")
                .append("</select></div></div></body></html>");

        Document doc = Jsoup.parse(html.toString());
        FavoritesParser.Result result = FavoritesParser.parseCategories(doc);
        assertEquals(1234, result.countArray[0]);
        assertEquals("Slot 0", result.catArray[0]);
        assertEquals(5, result.countArray[5]);
        assertEquals("Slot 5", result.catArray[5]);
        assertEquals("f", result.favOrder);
    }

    @Test
    public void testGalleryDetailParserFavoriteSlot() {
        GalleryDetail detail = new GalleryDetail();
        Document notFav = Jsoup.parse("<div id=\"gdf\"><a href=\"#\">Add to Favorites</a></div>");
        GalleryDetailParser.parseFavorite(detail, notFav.getElementById("gdf"));
        assertFalse(detail.isFavorited);
        assertEquals(-2, detail.favoriteSlot);
        assertNull(detail.favoriteName);

        Document favByColor = Jsoup.parse(
                "<div id=\"gdf\"><div class=\"i\" style=\"background-color:rgba(64,176,240,1)\"></div>Slot Six</div>"
        );
        GalleryDetailParser.parseFavorite(detail, favByColor.getElementById("gdf"));
        assertTrue(detail.isFavorited);
        assertEquals(6, detail.favoriteSlot);
        assertEquals("Slot Six", detail.favoriteName);

        Document favBySprite = Jsoup.parse(
                "<div id=\"gdf\"><div class=\"i\" style=\"background-image:url(https://ehgt.org/g/fav.png); background-position:0px -21px\"></div>Favorites 1</div>"
        );
        GalleryDetailParser.parseFavorite(detail, favBySprite.getElementById("gdf"));
        assertTrue(detail.isFavorited);
        assertEquals(1, detail.favoriteSlot);
        assertEquals("Favorites 1", detail.favoriteName);
    }

    @Test
    public void testNormalizeFavoriteNoteClamp() {
        assertEquals("", EhEngine.normalizeFavoriteNote(null));
        assertEquals("hello", EhEngine.normalizeFavoriteNote("  hello  "));
        StringBuilder longNote = new StringBuilder();
        for (int i = 0; i < 300; i++) {
            longNote.append('a');
        }
        assertEquals(EhEngine.MAX_FAV_NOTE_LENGTH, EhEngine.normalizeFavoriteNote(longNote.toString()).length());
    }

    @Test
    public void testCompareVersionWithSuffix() {
        assertEquals(-1, AppHelper.compareVersion("2.0.2.11-favplus.2", "2.0.2.11"));
        assertEquals(-1, AppHelper.compareVersion("2.0.2.11-favplus.2", "2.0.2.11-favplus.3"));
        assertEquals(-1, AppHelper.compareVersion("2.0.2.11-favplus.2", "2.0.2.12"));
        assertEquals(0, AppHelper.compareVersion("v2.0.2.11", "2.0.2.11"));
    }

    @Test
    public void testFavSlotOrderSanitizeAndSerialize() {
        assertArrayEquals(
                new int[]{0, 1, 2, 3, 4, 5, 6, 7, 8, 9},
                Settings.sanitizeFavSlotOrder(null)
        );
        assertArrayEquals(
                new int[]{3, 1, 0, 2, 4, 5, 6, 7, 8, 9},
                Settings.sanitizeFavSlotOrder("3, 1, 1, bad, 99, -1, 0, 2")
        );
        assertEquals(
                "9,2,0,1,3,4,5,6,7,8",
                Settings.serializeFavSlotOrder(new int[]{9, 2, 2, 42, -5})
        );
    }

    @Test
    public void testResolveFavDisplayNames() {
        String[] cloud = new String[]{"Cloud 0", "Cloud 1", "", null, "C4", "C5", "C6", "C7", "C8", "C9"};
        String[] alias = new String[]{"  Main  ", "", "   ", "Custom 3", null, "", "", "", "", ""};
        String[] resolved = Settings.resolveFavDisplayNames(cloud, alias);
        assertEquals("Main", resolved[0]);
        assertEquals("Cloud 1", resolved[1]);
        assertEquals("Favorites 2", resolved[2]);
        assertEquals("Custom 3", resolved[3]);
        assertEquals("C4", resolved[4]);
    }

    @Test
    public void testTagDisplayModeSanitizeAndFormatting() {
        assertEquals(Settings.TAG_DISPLAY_MODE_EN, Settings.sanitizeTagDisplayMode("0", true));
        assertEquals(Settings.TAG_DISPLAY_MODE_ZH, Settings.sanitizeTagDisplayMode("1", false));
        assertEquals(Settings.TAG_DISPLAY_MODE_ZH_EN, Settings.sanitizeTagDisplayMode("2", false));
        assertEquals(Settings.TAG_DISPLAY_MODE_ZH_EN, Settings.sanitizeTagDisplayMode("zh+en", false));
        assertEquals(Settings.TAG_DISPLAY_MODE_ZH, Settings.sanitizeTagDisplayMode(null, true));
        assertEquals(Settings.TAG_DISPLAY_MODE_EN, Settings.sanitizeTagDisplayMode(null, false));

        assertEquals("long hair", TagTranslationUtil.formatValue("long hair", "长发", Settings.TAG_DISPLAY_MODE_EN));
        assertEquals("长发", TagTranslationUtil.formatValue("long hair", "长发", Settings.TAG_DISPLAY_MODE_ZH));
        assertEquals("长发 (long hair)", TagTranslationUtil.formatValue("long hair", "长发", Settings.TAG_DISPLAY_MODE_ZH_EN));
        assertEquals("original", TagTranslationUtil.formatValue("original", "null", Settings.TAG_DISPLAY_MODE_ZH));
        assertEquals("original", TagTranslationUtil.formatValue("original", "", Settings.TAG_DISPLAY_MODE_ZH_EN));

        assertEquals("female:long hair", TagTranslationUtil.formatFullPair("female", "女性", "long hair", "长发", Settings.TAG_DISPLAY_MODE_EN));
        assertEquals("女性:长发", TagTranslationUtil.formatFullPair("female", "女性", "long hair", "长发", Settings.TAG_DISPLAY_MODE_ZH));
        assertEquals("女性:长发 (female:long hair)", TagTranslationUtil.formatFullPair("female", "女性", "long hair", "长发", Settings.TAG_DISPLAY_MODE_ZH_EN));
    }

    @Test
    public void testSanitizeDefaultFavSlot() {
        assertEquals(-2, Settings.sanitizeDefaultFavSlot(-99));
        assertEquals(-2, Settings.sanitizeDefaultFavSlot(-2));
        assertEquals(-1, Settings.sanitizeDefaultFavSlot(-1));
        assertEquals(0, Settings.sanitizeDefaultFavSlot(0));
        assertEquals(9, Settings.sanitizeDefaultFavSlot(9));
        assertEquals(-2, Settings.sanitizeDefaultFavSlot(10));
    }

    @Test
    public void testDownloadPaginationHelpers() {
        int[] choices = new int[]{50, 100, 200, 300, 500};
        assertEquals(50, DownloadPaginationController.sanitizePageSize(1, choices));
        assertEquals(500, DownloadPaginationController.sanitizePageSize(500, choices));
        assertEquals(50, DownloadPaginationController.sanitizePageSize(-10, choices));

        assertEquals(1, DownloadPaginationController.totalPageCount(0, 500));
        assertEquals(1, DownloadPaginationController.totalPageCount(500, 500));
        assertEquals(2, DownloadPaginationController.totalPageCount(501, 500));
        assertEquals(3, DownloadPaginationController.totalPageCount(1200, 500));

        assertEquals(1, DownloadPaginationController.clampPage(0, 1200, 500));
        assertEquals(2, DownloadPaginationController.clampPage(2, 1200, 500));
        assertEquals(2, DownloadPaginationController.clampPage(5, 700, 500));
        assertEquals(1, DownloadPaginationController.clampPage(4, 500, 500));
    }

    @Test
    public void testFavoriteUpdateResponseConfirmedWithGalpopForm() {
        String realExSuccess = "<!DOCTYPE html><html lang=\"en\"><head><title>ExHentai.org</title></head><body>"
                + "<div class=\"stuffbox\">"
                + "<div>Error 404 Love Story [AI Generated]</div>"
                + "<form id=\"galpop\" action=\"\" method=\"post\">"
                + "<p>[<a href=\"https://exhentai.org/g/1/abc/\" onclick=\"window.close(); return false\">Close Window</a>]</p>"
                + "<noscript><p>The requested action has been performed.</p></noscript>"
                + "<script type=\"text/javascript\">"
                + "if(window.opener.document.getElementById(\"favoritelink\") != undefined) {"
                + "window.opener.document.getElementById(\"fav\").innerHTML='<div></div>';"
                + "}</script></form></div></body></html>";
        assertEquals(true, EhEngine.isFavoriteUpdateResponseConfirmed(200, realExSuccess));

        String noscriptOnly = "<html><body><form id=\"galpop\"><noscript><p>The requested action has been performed.</p></noscript></form></body></html>";
        assertEquals(true, EhEngine.isFavoriteUpdateResponseConfirmed(200, noscriptOnly));

        String reRenderedForm = "<html><body><form id=\"galpop\"><input name=\"favcat\" value=\"0\"><textarea name=\"favnote\"></textarea></form></body></html>";
        assertEquals(false, EhEngine.isFavoriteUpdateResponseConfirmed(200, reRenderedForm));

        String loginPage = "<html><body><p>This page requires you to log on.</p></body></html>";
        assertEquals(false, EhEngine.isFavoriteUpdateResponseConfirmed(200, loginPage));

        String errorPage = "<html><body><div class=\"error\">An error occurred</div></body></html>";
        assertEquals(false, EhEngine.isFavoriteUpdateResponseConfirmed(200, errorPage));

        String empty200 = "";
        assertEquals(false, EhEngine.isFavoriteUpdateResponseConfirmed(200, empty200));
    }
}
