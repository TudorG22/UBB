package socialnetwork.util.paging;

public class Pageable {
    private final int pageNumber;
    private final int pageSize;

    public Pageable(int pageNumber, int pageSize) {
        if (pageNumber < 0 || pageSize <= 0) {
            throw new IllegalArgumentException("Numarul paginii trebuie sa fie cel putin 0, iar dimensiunea pozitiva.");
        }
        this.pageNumber = pageNumber;
        this.pageSize = pageSize;
    }

    public int getPageNumber() { return pageNumber; }
    public int getPageSize() { return pageSize; }
}
