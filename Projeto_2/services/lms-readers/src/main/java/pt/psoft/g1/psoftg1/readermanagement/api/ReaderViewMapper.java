package pt.psoft.g1.psoftg1.readermanagement.api;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import pt.psoft.g1.psoftg1.readermanagement.model.ReaderDetails;

import java.util.List;

@Component
public class ReaderViewMapper {

    public ReaderView toReaderView(ReaderDetails reader) {
        ReaderView view = new ReaderView();
        populateCommonFields(view, reader);
        return view;
    }

    public ReaderQuoteView toReaderQuoteView(ReaderDetails reader) {
        ReaderQuoteView view = new ReaderQuoteView();
        populateCommonFields(view, reader);
        return view;
    }

    public List<ReaderView> toReaderView(List<ReaderDetails> readers) {
        return readers.stream().map(this::toReaderView).toList();
    }

    private void populateCommonFields(ReaderView view, ReaderDetails reader) {
        view.setReaderNumber(reader.getReaderNumber());
        view.setEmail(reader.getUsername());
        view.setFullName(reader.getFullName());
        // ISO date (2000-01-01), as in P1: BirthDate.toString() has no leading zeros
        view.setBirthDate(reader.getBirthDate() != null ? reader.getBirthDate().getBirthDate().toString() : null);
        view.setPhoneNumber(reader.getPhoneNumber());
        view.setGdprConsent(reader.isGdprConsent());
        view.setMarketingConsent(reader.isMarketingConsent());
        view.setThirdPartySharingConsent(reader.isThirdPartySharingConsent());
        view.setInterestList(reader.getInterestList());
        view.setMembershipStatus(reader.getMembershipStatus() != null ? reader.getMembershipStatus().name() : null);
        view.setBlockedForLending(reader.isBlockedForLending());
        if (reader.getPhotoURI() != null && !reader.getPhotoURI().isBlank()) {
            try {
                String photoLink = ServletUriComponentsBuilder.fromCurrentContextPath()
                        .path("/api/readers/")
                        .path(reader.getReaderNumber())
                        .path("/photo")
                        .toUriString();
                view.setPhoto(photoLink);
            } catch (IllegalStateException ex) {
                view.setPhoto("/api/readers/" + reader.getReaderNumber() + "/photo");
            }
        }
    }
}
