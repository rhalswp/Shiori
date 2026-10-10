package com.shiori.book.entity;

import com.shiori.user.entity.User;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;

class UserBookTest {

    @Test
    void createsWish() {
        User user = mock(User.class);
        Book book = mock(Book.class);

        UserBook entry = UserBook.wish(
                user,
                book
        );

        assertEquals(user, entry.getUser());
        assertEquals(book, entry.getBook());
        assertEquals(
                ShelfStatus.WISH,
                entry.getShelfStatus()
        );
        assertNull(entry.getReadAt());
    }
}