package com.apulia.memberservice.service;

import com.apulia.memberservice.model.Member;
import com.apulia.memberservice.repository.MemberRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class MemberServiceTest {

    @Test
    void deleteMemberMarksTheMemberDeletedWithoutRemovingIt() {
        MemberRepository repository = mock(MemberRepository.class);
        Member member = new Member(1, "First", "Last", "City", "+393331234567");
        when(repository.findById(1)).thenReturn(Optional.of(member));
        MemberService service = new MemberService(repository);

        service.deleteMember(1);

        assertThat(member.getDeletedAt()).isNotNull();
        verify(repository).save(member);
        verify(repository, never()).deleteById(1);
    }
}
