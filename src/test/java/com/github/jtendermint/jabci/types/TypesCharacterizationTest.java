package com.github.jtendermint.jabci.types;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.google.protobuf.ByteString;
import com.google.protobuf.InvalidProtocolBufferException;
import com.google.protobuf.Timestamp;

/** Characterization tests for the generated protobuf message types. */
public class TypesCharacterizationTest {

    private static ByteString bs(String s) {
        return ByteString.copyFromUtf8(s);
    }

    private static PubKey pubKey() {
        return PubKey.newBuilder().setType("ed25519").setData(bs("k")).build();
    }

    private static Event event() {
        return Event.newBuilder().setType("t")
                .addAttributes(KVPair.newBuilder().setKey(bs("a")).setValue(bs("b")))
                .build();
    }

    private static ConsensusParams params() {
        return ConsensusParams.newBuilder()
                .setBlock(BlockParams.newBuilder().setMaxBytes(10).setMaxGas(20))
                .setEvidence(EvidenceParams.newBuilder().setMaxAge(7))
                .setValidator(ValidatorParams.newBuilder().addPubKeyTypes("ed25519"))
                .build();
    }

    @Test
    public void simpleMessagesRoundTrip() throws InvalidProtocolBufferException {
        RequestEcho e = RequestEcho.newBuilder().setMessage("hi").build();
        assertEquals(e, RequestEcho.parseFrom(e.toByteArray()));
        assertEquals("hi", e.getMessage());
        assertEquals("", RequestEcho.getDefaultInstance().getMessage());

        ResponseEcho re = ResponseEcho.newBuilder().setMessage("yo").build();
        assertEquals("yo", ResponseEcho.parseFrom(re.toByteArray()).getMessage());

        ResponseException ex = ResponseException.newBuilder().setError("boom").build();
        assertEquals("boom", ResponseException.parseFrom(ex.toByteArray()).getError());

        RequestInfo ri = RequestInfo.newBuilder().setVersion("v").setBlockVersion(1).setP2PVersion(2).build();
        RequestInfo ri2 = RequestInfo.parseFrom(ri.toByteArray());
        assertEquals("v", ri2.getVersion());
        assertEquals(1L, ri2.getBlockVersion());
        assertEquals(2L, ri2.getP2PVersion());

        ResponseInfo rsi = ResponseInfo.newBuilder().setData("d").setVersion("v").setAppVersion(3)
                .setLastBlockHeight(9).setLastBlockAppHash(bs("h")).build();
        ResponseInfo rsi2 = ResponseInfo.parseFrom(rsi.toByteArray());
        assertEquals(rsi, rsi2);
        assertEquals(9L, rsi2.getLastBlockHeight());
        assertEquals(bs("h"), rsi2.getLastBlockAppHash());

        RequestSetOption so = RequestSetOption.newBuilder().setKey("k").setValue("v").build();
        assertEquals(so, RequestSetOption.parseFrom(so.toByteArray()));
        ResponseSetOption rso = ResponseSetOption.newBuilder().setCode(4).setLog("l").setInfo("i").build();
        ResponseSetOption rso2 = ResponseSetOption.parseFrom(rso.toByteArray());
        assertEquals(4, rso2.getCode());
        assertEquals("l", rso2.getLog());
        assertEquals("i", rso2.getInfo());

        RequestQuery q = RequestQuery.newBuilder().setData(bs("d")).setPath("/p").setHeight(5).setProve(true).build();
        RequestQuery q2 = RequestQuery.parseFrom(q.toByteArray());
        assertEquals(q, q2);
        assertTrue(q2.getProve());
        assertEquals("/p", q2.getPath());
    }

    @Test
    public void responseBuildersRoundTrip() throws InvalidProtocolBufferException {
        ResponseQuery rq = ResponseQuery.newBuilder().setCode(1).setLog("l").setInfo("i").setIndex(2)
                .setKey(bs("k")).setValue(bs("v")).setHeight(3).setCodespace("cs")
                .setProof(Proof.newBuilder().addOps(ProofOp.newBuilder().setType("t").setKey(bs("k")).setData(bs("d"))))
                .build();
        ResponseQuery rq2 = ResponseQuery.parseFrom(rq.toByteArray());
        assertEquals(rq, rq2);
        assertTrue(rq2.hasProof());
        assertEquals(1, rq2.getProof().getOpsCount());
        assertEquals("t", rq2.getProof().getOps(0).getType());
        assertEquals("cs", rq2.getCodespace());

        ResponseCheckTx ct = ResponseCheckTx.newBuilder().setCode(1).setData(bs("d")).setLog("l").setInfo("i")
                .setGasWanted(5).setGasUsed(4).addEvents(event()).setCodespace("c").build();
        ResponseCheckTx ct2 = ResponseCheckTx.parseFrom(ct.toByteArray());
        assertEquals(ct, ct2);
        assertEquals(5L, ct2.getGasWanted());
        assertEquals(1, ct2.getEventsCount());
        assertEquals(ct.hashCode(), ct2.hashCode());

        ResponseDeliverTx dt = ResponseDeliverTx.newBuilder().setCode(2).setData(bs("d")).setGasWanted(1)
                .setGasUsed(1).addEvents(event()).addEvents(event()).build();
        ResponseDeliverTx dt2 = ResponseDeliverTx.parseFrom(dt.toByteArray());
        assertEquals(dt, dt2);
        assertEquals(2, dt2.getEventsCount());
        assertEquals(dt.toBuilder().clearEvents().build().getEventsCount(), 0);

        ResponseBeginBlock bb = ResponseBeginBlock.newBuilder().addEvents(event()).build();
        assertEquals(bb, ResponseBeginBlock.parseFrom(bb.toByteArray()));

        ResponseEndBlock eb = ResponseEndBlock.newBuilder()
                .addValidatorUpdates(ValidatorUpdate.newBuilder().setPubKey(pubKey()).setPower(3))
                .setConsensusParamUpdates(params()).addEvents(event()).build();
        ResponseEndBlock eb2 = ResponseEndBlock.parseFrom(eb.toByteArray());
        assertEquals(eb, eb2);
        assertEquals(3L, eb2.getValidatorUpdates(0).getPower());
        assertTrue(eb2.hasConsensusParamUpdates());
        assertEquals(20L, eb2.getConsensusParamUpdates().getBlock().getMaxGas());

        ResponseInitChain ic = ResponseInitChain.newBuilder().setConsensusParams(params())
                .addValidators(ValidatorUpdate.newBuilder().setPubKey(pubKey()).setPower(1)).build();
        assertEquals(ic, ResponseInitChain.parseFrom(ic.toByteArray()));
    }

    @Test
    public void requestInitChainAndBeginBlock() throws InvalidProtocolBufferException {
        RequestInitChain ic = RequestInitChain.newBuilder()
                .setTime(Timestamp.newBuilder().setSeconds(100).setNanos(5))
                .setChainId("chain").setConsensusParams(params())
                .addValidators(ValidatorUpdate.newBuilder().setPubKey(pubKey()).setPower(9))
                .setAppStateBytes(bs("state")).build();
        RequestInitChain ic2 = RequestInitChain.parseFrom(ic.toByteArray());
        assertEquals(ic, ic2);
        assertEquals("chain", ic2.getChainId());
        assertEquals(100L, ic2.getTime().getSeconds());
        assertEquals(1, ic2.getValidatorsCount());
        assertFalse(RequestInitChain.getDefaultInstance().hasTime());

        Header h = Header.newBuilder().setChainId("c").setHeight(4).setNumTxs(1).setTotalTxs(2)
                .setTime(Timestamp.newBuilder().setSeconds(1))
                .setLastCommitHash(bs("a")).setDataHash(bs("b")).setValidatorsHash(bs("c"))
                .setNextValidatorsHash(bs("d")).setConsensusHash(bs("e")).setAppHash(bs("f"))
                .setLastResultsHash(bs("g")).setEvidenceHash(bs("h")).setProposerAddress(bs("p")).build();
        Header h2 = Header.parseFrom(h.toByteArray());
        assertEquals(h, h2);
        assertEquals(4L, h2.getHeight());
        assertEquals(bs("p"), h2.getProposerAddress());
        assertFalse(h2.hasVersion());

        Evidence ev = Evidence.newBuilder().setType("dup")
                .setValidator(Validator.newBuilder().setAddress(bs("a")).setPower(2))
                .setHeight(3).setTime(Timestamp.newBuilder().setSeconds(2)).setTotalVotingPower(10).build();
        Evidence ev2 = Evidence.parseFrom(ev.toByteArray());
        assertEquals(ev, ev2);
        assertEquals(10L, ev2.getTotalVotingPower());

        LastCommitInfo lci = LastCommitInfo.newBuilder().setRound(2)
                .addVotes(VoteInfo.newBuilder().setValidator(Validator.newBuilder().setPower(1))
                        .setSignedLastBlock(true))
                .build();
        LastCommitInfo lci2 = LastCommitInfo.parseFrom(lci.toByteArray());
        assertEquals(lci, lci2);
        assertTrue(lci2.getVotes(0).getSignedLastBlock());

        RequestBeginBlock bb = RequestBeginBlock.newBuilder().setHash(bs("hash")).setHeader(h)
                .setLastCommitInfo(lci).addByzantineValidators(ev).build();
        RequestBeginBlock bb2 = RequestBeginBlock.parseFrom(bb.toByteArray());
        assertEquals(bb, bb2);
        assertEquals(1, bb2.getByzantineValidatorsCount());
        assertEquals("c", bb2.getHeader().getChainId());
        assertEquals(bb.getSerializedSize(), bb.toByteArray().length);
    }

    @Test
    public void wrappersOneofBehaviour() throws InvalidProtocolBufferException {
        Request def = Request.getDefaultInstance();
        assertEquals(Request.ValueCase.VALUE_NOT_SET, def.getValueCase());

        Request r = Request.newBuilder().setEcho(RequestEcho.newBuilder().setMessage("m")).build();
        assertEquals(Request.ValueCase.ECHO, r.getValueCase());
        assertTrue(r.hasEcho());
        assertFalse(r.hasInfo());
        Request r2 = Request.parseFrom(r.toByteArray());
        assertEquals(r, r2);

        // later setter replaces earlier one in the oneof
        Request r3 = r.toBuilder().setQuery(RequestQuery.newBuilder().setPath("p")).build();
        assertEquals(Request.ValueCase.QUERY, r3.getValueCase());
        assertFalse(r3.hasEcho());
        assertNotEquals(r, r3);
        assertEquals(Request.ValueCase.VALUE_NOT_SET, r3.toBuilder().clearValue().getValueCase());

        Response p = Response.newBuilder().setException(ResponseException.newBuilder().setError("x")).build();
        assertEquals(Response.ValueCase.EXCEPTION, p.getValueCase());
        assertEquals(p, Response.parseFrom(p.toByteArray()));
        Response p2 = Response.newBuilder().setCheckTx(ResponseCheckTx.newBuilder().setCode(3)).build();
        assertEquals(3, Response.parseFrom(p2.toByteArray()).getCheckTx().getCode());
        assertEquals(Response.ValueCase.CHECK_TX, p2.getValueCase());
    }

    @Test
    public void smallTypes() throws InvalidProtocolBufferException {
        KVPair kv = KVPair.newBuilder().setKey(bs("k")).setValue(bs("v")).build();
        assertEquals(kv, KVPair.parseFrom(kv.toByteArray()));
        KI64Pair ki = KI64Pair.newBuilder().setKey(bs("k")).setValue(-5).build();
        assertEquals(-5L, KI64Pair.parseFrom(ki.toByteArray()).getValue());
        BlockID bid = BlockID.newBuilder().setHash(bs("h")).build();
        assertEquals(bs("h"), BlockID.parseFrom(bid.toByteArray()).getHash());
        BlockParams bp = BlockParams.newBuilder().setMaxBytes(1).setMaxGas(-1).build();
        assertEquals(-1L, BlockParams.parseFrom(bp.toByteArray()).getMaxGas());
        PubKey pk = pubKey();
        assertEquals(pk, PubKey.parseFrom(pk.toByteArray()));
        ValidatorUpdate vu = ValidatorUpdate.newBuilder().setPubKey(pk).setPower(8).build();
        assertEquals(vu, ValidatorUpdate.parseFrom(vu.toByteArray()));
        VoteInfo vi = VoteInfo.newBuilder().setSignedLastBlock(true).build();
        assertEquals(vi, VoteInfo.parseFrom(vi.toByteArray()));
        Event ev = event();
        assertEquals(ev, Event.parseFrom(ev.toByteArray()));
        ConsensusParams cp = params();
        assertEquals(cp, ConsensusParams.parseFrom(cp.toByteArray()));
        ProofOp op = ProofOp.newBuilder().setType("t").build();
        assertEquals(op, ProofOp.parseFrom(op.toByteArray()));
        Proof pr = Proof.newBuilder().addOps(op).build();
        assertEquals(pr, Proof.parseFrom(pr.toByteArray()));
        assertEquals(1, pr.getOpsCount());
    }

    @Test
    public void builderMergeAndClear() {
        ResponseEcho a = ResponseEcho.newBuilder().setMessage("a").build();
        ResponseEcho.Builder b = ResponseEcho.newBuilder().mergeFrom(a);
        assertEquals("a", b.getMessage());
        assertEquals("", b.clear().getMessage());
        assertEquals(ResponseEcho.getDefaultInstance(), b.build());

        RequestQuery.Builder qb = RequestQuery.newBuilder().setHeight(3).setProve(true);
        qb.clearHeight().clearProve();
        assertEquals(RequestQuery.getDefaultInstance(), qb.build());
        assertTrue(qb.isInitialized());
    }

    @Test
    public void invalidBytesFailToParse() {
        // tag 1 with wire type 2, claims length 5 but has none
        byte[] bad = new byte[] { 0x0a, 0x05 };
        org.junit.jupiter.api.Assertions.assertThrows(InvalidProtocolBufferException.class,
                () -> RequestEcho.parseFrom(bad));
    }
}
