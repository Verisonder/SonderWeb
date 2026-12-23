## SonderWeb 7.5.0

**Faster**
- Opening the app: only the tab you're on starts; the others start when you go to them.
- Searching: the connection to your search engine is made while you type, so results start loading sooner (normal tabs of your first profile). Nothing you type is sent before you search.
- Scrolling, loading pages and typing an address do much less work on the main thread, so they should feel smoother.
- Going from the start page to a site no longer waits for the last page's colours.
- Close all and Undo no longer load tabs one after another.

**More stable**
- A search or page no longer waits up to 30 seconds for a lost DNS lookup when Secure DNS is on: it gives up after 6 seconds, and what you just searched for or opened is tried once more by itself.
- Pages your phone closes in the background come back when you return to them, with their back history.
- A page that keeps crashing stops after three times and offers Try again.
- A full phone storage can no longer crash the app when history is saved.
- Pages that really are black no longer set off the black screen repair.

**Search widget**
- Your apps on the widget have a bigger touch area (Android 12 and newer).
