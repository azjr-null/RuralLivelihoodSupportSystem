package rlsms.util;

import rlsms.model.Beneficiary;
import rlsms.model.LivelihoodScheme;
import rlsms.model.SupportRecord;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/** Serializable container used for binary (ObjectOutputStream) snapshots. */
public class Snapshot implements Serializable {
    private static final long serialVersionUID = 1L;
    public final ArrayList<Beneficiary> beneficiaries = new ArrayList<>();
    public final ArrayList<LivelihoodScheme> schemes = new ArrayList<>();
    public final ArrayList<SupportRecord> records = new ArrayList<>();

    public Snapshot(List<Beneficiary> b, List<LivelihoodScheme> s, List<SupportRecord> r) {
        beneficiaries.addAll(b);
        schemes.addAll(s);
        records.addAll(r);
    }
}
