// E01: injection through a field annotated with @Autowired (no constructor injection).
package edgecases.e01;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
class InvoiceArchiver {

    @Autowired
    private InvoiceStore invoiceStore;

    private int archivedCount;

    public void archive(String invoiceNumber) {
        invoiceStore.moveToArchive(invoiceNumber);
        archivedCount++;
    }
}

interface InvoiceStore {
    void moveToArchive(String invoiceNumber);
}
