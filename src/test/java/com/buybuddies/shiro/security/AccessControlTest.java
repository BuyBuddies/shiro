package com.buybuddies.shiro.security;

import com.buybuddies.shiro.data.depot.Depot;
import com.buybuddies.shiro.data.depot.DepotRepository;
import com.buybuddies.shiro.data.depot_item.StoredItem;
import com.buybuddies.shiro.data.depot_item.StoredItemRepository;
import com.buybuddies.shiro.data.enums.GroceryListStatus;
import com.buybuddies.shiro.data.enums.ItemCategory;
import com.buybuddies.shiro.data.enums.MeasurementUnit;
import com.buybuddies.shiro.data.grocery_item.GroceryItem;
import com.buybuddies.shiro.data.grocery_item.GroceryItemRepository;
import com.buybuddies.shiro.data.grocery_list.GroceryList;
import com.buybuddies.shiro.data.grocery_list.GroceryListRepository;
import com.buybuddies.shiro.data.grocery_list_item.GroceryListItem;
import com.buybuddies.shiro.data.grocery_list_item.GroceryListItemRepository;
import com.buybuddies.shiro.data.home.Home;
import com.buybuddies.shiro.data.home.HomeRepository;
import com.buybuddies.shiro.data.user.Role;
import com.buybuddies.shiro.data.user.User;
import com.buybuddies.shiro.data.user.UserRepository;
import com.google.firebase.FirebaseApp;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseAuthException;
import com.google.firebase.auth.FirebaseToken;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Anna owns everything, Ben is a member, Eve is a stranger with a valid account
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AccessControlTest {
    @MockitoBean FirebaseApp firebaseApp;
    @MockitoBean FirebaseAuth firebaseAuth;

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired HomeRepository homes;
    @Autowired DepotRepository depots;
    @Autowired StoredItemRepository storedItems;
    @Autowired GroceryItemRepository groceryItems;
    @Autowired GroceryListRepository lists;
    @Autowired GroceryListItemRepository listItems;

    private User anna;
    private User eve;
    private Home home;
    private Depot depot;
    private StoredItem storedItem;
    private GroceryItem milk;
    private GroceryList list;
    private GroceryList evesList;
    private GroceryListItem item;

    @BeforeEach
    void setUp() throws Exception {
        anna = user("anna", Role.USER);
        User ben = user("ben", Role.USER);
        eve = user("eve", Role.USER);
        user("admin", Role.ADMIN);
        token("new", true);

        milk = new GroceryItem();
        milk.setName("Milk");
        milk.setDescription("");
        milk.setCategory(ItemCategory.OTHER);
        milk.setUnit(MeasurementUnit.PIECE);
        groceryItems.save(milk);

        home = new Home();
        home.setName("Home");
        home.setOwner(anna);
        home.setMembers(new HashSet<>(Set.of(ben)));
        homes.save(home);

        depot = new Depot();
        depot.setName("Pantry");
        depot.setHome(home);
        depots.save(depot);

        storedItem = new StoredItem();
        storedItem.setDepot(depot);
        storedItem.setGroceryItem(milk);
        storedItem.setQuantity(1.0);
        storedItem.setUnit(MeasurementUnit.PIECE);
        storedItem.setExpirationDate(LocalDateTime.of(2020, 1, 1, 0, 0));
        storedItems.save(storedItem);

        list = list(anna);
        list.getMembers().add(ben);
        evesList = list(eve);
        item = new GroceryListItem();
        item.setGroceryList(list);
        item.setGroceryItem(milk);
        item.setQuantity(1.0);
        item.setUnit(MeasurementUnit.PIECE);
        listItems.saveAndFlush(item);
    }

    private void token(String name, boolean emailVerified) throws Exception {
        FirebaseToken token = mock(FirebaseToken.class);
        when(token.getUid()).thenReturn(name);
        when(token.getEmail()).thenReturn(name + "@example.com");
        when(token.isEmailVerified()).thenReturn(emailVerified);
        when(firebaseAuth.verifyIdToken(name)).thenReturn(token);
    }

    private User user(String name, Role role) throws Exception {
        token(name, true);
        User user = new User();
        user.setFirebaseUid(name);
        user.setEmail(name + "@example.com");
        user.setName(name);
        user.setRole(role);
        return users.save(user);
    }

    private GroceryList list(User owner) {
        GroceryList groceryList = new GroceryList();
        groceryList.setName("Weekly");
        groceryList.setOwner(owner);
        groceryList.setStatus(GroceryListStatus.ACTIVE);
        return lists.save(groceryList);
    }

    private ResultActions call(String user, String method, String path, String body) throws Exception {
        String url = path
                .replace("{home}", home.getId().toString())
                .replace("{depot}", depot.getId().toString())
                .replace("{stored}", storedItem.getId().toString())
                .replace("{list}", list.getId().toString())
                .replace("{item}", item.getId().toString())
                .replace("{milk}", milk.getId().toString())
                .replace("{anna}", anna.getId().toString())
                .replace("{eve}", eve.getId().toString());
        MockHttpServletRequestBuilder request = request(HttpMethod.valueOf(method), url)
                .contentType(MediaType.APPLICATION_JSON);
        if (body != null) {
            request.content(body);
        }
        if (user != null) {
            request.header("Authorization", "Bearer " + user);
        }
        return mvc.perform(request);
    }

    private String itemJson(Long id, Long listId) {
        return """
                {"id": %d, "groceryListId": %d, "groceryItemName": "Milk", "quantity": 5, "unit": "PIECE", "status": "PENDING"}
                """.formatted(id, listId);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', nullValues = "-", textBlock = """
            GET    | /api/homes/{home}                       | -
            PUT    | /api/homes/{home}                       | {"name":"x","ownerId":{eve}}
            DELETE | /api/homes/{home}                       | -
            POST   | /api/homes/{home}/members/{eve}         | -
            DELETE | /api/homes/{home}/members/{anna}        | -
            DELETE | /api/homes/{home}/members/{eve}         | -
            GET    | /api/homes/owner/{anna}                 | -
            GET    | /api/homes/member/{anna}                | -
            POST   | /api/depots                             | {"name":"x","homeId":{home}}
            GET    | /api/depots/{depot}                     | -
            GET    | /api/depots/home/{home}                 | -
            GET    | /api/depots/home/{home}/search?name=p   | -
            PUT    | /api/depots/{depot}                     | {"name":"x"}
            DELETE | /api/depots/{depot}                     | -
            POST   | /api/stored-items                       | {"depotId":{depot},"groceryItemName":"Milk","quantity":1}
            GET    | /api/stored-items/{stored}              | -
            GET    | /api/stored-items/depot/{depot}         | -
            GET    | /api/stored-items/depot/{depot}/expiring?beforeDate=2030-01-01T00:00:00 | -
            PUT    | /api/stored-items/{stored}              | {"quantity":2,"unit":"PIECE"}
            PATCH  | /api/stored-items/{stored}/quantity?quantityChange=1 | -
            DELETE | /api/stored-items/{stored}              | -
            GET    | /api/grocery-lists/{list}               | -
            PUT    | /api/grocery-lists/{list}               | {"name":"x"}
            PUT    | /api/grocery-lists/{list}/name          | x
            DELETE | /api/grocery-lists/{list}               | -
            GET    | /api/grocery-lists/{list}/members       | -
            DELETE | /api/grocery-lists/{list}/members/anna  | -
            DELETE | /api/grocery-lists/{list}/members?email=ben@example.com | -
            POST   | /api/grocery_list_items                 | {"groceryListId":{list},"groceryItemName":"Milk","quantity":1}
            GET    | /api/grocery_list_items/{item}          | -
            GET    | /api/grocery_list_items/list/{list}     | -
            GET    | /api/grocery_list_items/list/{list}/status/PENDING | -
            PUT    | /api/grocery_list_items/{item}          | {"quantity":2,"unit":"PIECE","status":"PENDING"}
            PATCH  | /api/grocery_list_items/{item}/status   | "PURCHASED"
            DELETE | /api/grocery_list_items/delete          | {"id":{item}}
            PUT    | /api/grocery-items/{milk}               | {"name":"x"}
            DELETE | /api/grocery-items/{milk}               | -
            """)
    void strangerIsForbiddenAndAnonymousIsUnauthorized(String method, String path, String body) throws Exception {
        String json = body == null ? null : body
                .replace("{home}", home.getId().toString())
                .replace("{depot}", depot.getId().toString())
                .replace("{list}", list.getId().toString())
                .replace("{item}", item.getId().toString())
                .replace("{eve}", eve.getId().toString());

        call(null, method, path, json).andExpect(status().isUnauthorized());
        call("eve", method, path, json).andExpect(status().isForbidden());
    }

    @Test
    void collectionsOnlyContainWhatTheUserCanAccess() throws Exception {
        for (String path : new String[]{"/api/homes", "/api/depots", "/api/grocery_list_items/user",
                "/api/stored-items/expiring?beforeDate=2030-01-01T00:00:00"}) {
            call("eve", "GET", path, null).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
            call("anna", "GET", path, null).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
            call("ben", "GET", path, null).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        }
    }

    @Test
    void strangerCannotJoinAListByClaimingToOwnIt() throws Exception {
        String body = "{\"id\": %d, \"ownerId\": \"eve\", \"name\": \"x\"}".formatted(list.getId());
        call("eve", "POST", "/api/grocery-lists/members/email?memberEmail=eve@example.com", body)
                .andExpect(status().isForbidden());
    }

    @Test
    void strangerCannotEditAnItemThroughTheirOwnList() throws Exception {
        call("eve", "POST", "/api/grocery_list_items/create_or_update", itemJson(item.getId(), evesList.getId()))
                .andExpect(status().isForbidden());
        assertThat(item.getQuantity()).isEqualTo(1.0);
    }

    @Test
    void newHomeBelongsToTheCaller() throws Exception {
        call("eve", "POST", "/api/homes", "{\"name\":\"x\",\"ownerId\":%d}".formatted(anna.getId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerId").value(eve.getId()));
    }

    @Test
    void ownerAndMemberCanUseTheList() throws Exception {
        for (String user : new String[]{"anna", "ben"}) {
            call(user, "GET", "/api/grocery-lists", null).andExpect(jsonPath("$", hasSize(1)));
            call(user, "GET", "/api/grocery-lists/{list}", null).andExpect(status().isOk());
            call(user, "GET", "/api/stored-items/{stored}", null).andExpect(status().isOk());
            call(user, "POST", "/api/grocery_list_items/create_or_update", itemJson(item.getId(), list.getId()))
                    .andExpect(status().isOk());
        }
        call("anna", "POST", "/api/grocery-lists", "{\"id\":\"\",\"name\":\"New\",\"ownerId\":\"eve\",\"createdAt\":\"2026-12-22T10:00:00Z\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ownerId").value("anna"));
        call("ben", "DELETE", "/api/grocery-lists/{list}", null).andExpect(status().isForbidden());
        call("admin", "PUT", "/api/grocery-items/{milk}",
                "{\"name\":\"Milk\",\"description\":\"\",\"category\":\"OTHER\",\"unit\":\"PIECE\"}")
                .andExpect(status().isOk());
    }

    @Test
    void missingResourcesAreNotReportedAsAuthenticationFailures() throws Exception {
        call("anna", "GET", "/api/grocery-lists/999999", null).andExpect(status().isNotFound());
        call("anna", "GET", "/api/homes/999999", null).andExpect(status().isNotFound());
    }

    @Test
    void newUserCanRegisterButOnlyWithAVerifiedEmail() throws Exception {
        String body = "{\"email\":\"%s@example.com\",\"name\":\"New User\"}";
        call("new", "POST", "/api/auth/register", body.formatted("new")).andExpect(status().isCreated());
        call("new", "POST", "/api/auth/register", body.formatted("new")).andExpect(status().isConflict());

        token("mallory", false);
        call("mallory", "POST", "/api/auth/register", body.formatted("mallory")).andExpect(status().isForbidden());
        token("other", true);
        call("other", "POST", "/api/auth/register", body.formatted("anna")).andExpect(status().isBadRequest());
    }

    @Test
    void invalidTokenIsUnauthorizedEverywhere() throws Exception {
        when(firebaseAuth.verifyIdToken("bad")).thenThrow(mock(FirebaseAuthException.class));
        call("bad", "GET", "/api/auth/check", null).andExpect(status().isUnauthorized());
        call("bad", "GET", "/api/grocery-lists", null).andExpect(status().isUnauthorized());
    }

    @Test
    void onlyHealthIsPublicOutsideTheApi() throws Exception {
        mvc.perform(request(HttpMethod.GET, "/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components").doesNotExist());
        mvc.perform(request(HttpMethod.GET, "/actuator/info")).andExpect(status().isUnauthorized());
        mvc.perform(request(HttpMethod.GET, "/h2-console")).andExpect(status().isUnauthorized());
    }
}
