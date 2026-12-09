package gr.hua.dit.noc.core.impl;

import gr.hua.dit.noc.core.LookupService;
import gr.hua.dit.noc.core.model.LookupResult;
import gr.hua.dit.noc.core.model.PersonType;
import java.util.Locale;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;

@Service
public class DirectoryLookupService implements LookupService {

    private final JdbcClient database;

    public DirectoryLookupService(JdbcClient database) {
        this.database = database;
    }

    @Override
    public LookupResult lookupByHuaId(String huaId) {
        String academicId = huaId.strip().toLowerCase(Locale.ROOT);
        return this.database.sql("SELECT person_type FROM directory_entry WHERE academic_id = ?")
            .param(academicId)
            .query(String.class)
            .optional()
            .map(PersonType::valueOf)
            .map(role -> new LookupResult(huaId, true, academicId, role))
            .orElseGet(() -> LookupResult.empty(huaId));
    }
}
