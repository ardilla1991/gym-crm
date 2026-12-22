package com.epam.training.gym.common.messaging;

/** Names that the sender and the receiver of the workload messages must share. */
public final class WorkloadMessaging {

    public static final String QUEUE = "trainer-workload";
    public static final String DEAD_LETTER_QUEUE = QUEUE + ".DLQ";
    public static final String ERROR_PROPERTY = "errorReason";
    /** Messages of one group go to one consumer, in the order they were sent. */
    public static final String GROUP_PROPERTY = "JMSXGroupID";
    public static final String TYPE_PROPERTY = "_type";
    public static final String TYPE_ID = "workload";
    public static final String TRANSACTION_ID_PROPERTY = "transactionId";

    private WorkloadMessaging() {
    }
}
